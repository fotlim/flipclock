using System.Collections.Concurrent;
using System.Net;
using System.Net.Sockets;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;

namespace FlipClockHelper;

public sealed class WebSocketServer : IDisposable
{
    private readonly HelperConfig _config;
    private readonly List<WsClient> _clients = new();
    private TcpListener? _listener;
    private CancellationTokenSource? _cts;

    public event Action<int>? ClientCountChanged;
    public Func<MediaState>? StateProvider { get; set; }
    public Func<string, long, Task>? CommandHandler { get; set; }

    public WebSocketServer(HelperConfig config)
    {
        _config = config;
    }

    public void Start()
    {
        _listener = new TcpListener(IPAddress.Any, _config.Port);
        _listener.Start();
        _cts = new CancellationTokenSource();
        _ = AcceptLoopAsync(_cts.Token);
        Log.Write($"WS 监听 0.0.0.0:{_config.Port}");
    }

    private async Task AcceptLoopAsync(CancellationToken token)
    {
        while (!token.IsCancellationRequested)
        {
            try
            {
                var tcp = await _listener!.AcceptTcpClientAsync(token);
                _ = HandleClientAsync(tcp, token);
            }
            catch (OperationCanceledException)
            {
                break;
            }
            catch (Exception ex)
            {
                Log.Write("接受连接失败: " + ex.Message);
            }
        }
    }

    private async Task HandleClientAsync(TcpClient tcp, CancellationToken token)
    {
        var stream = tcp.GetStream();
        try
        {
            var key = await ReadHandshakeKeyAsync(stream, token);
            if (key is null)
            {
                tcp.Close();
                return;
            }
            await WriteHandshakeAsync(stream, key);
            var client = new WsClient(tcp, stream);
            lock (_clients) _clients.Add(client);
            Log.Write($"连接 {tcp.Client.RemoteEndPoint}");

            await ReceiveLoopAsync(client, token);
        }
        catch (Exception ex)
        {
            Log.Write("客户端异常: " + ex.Message);
        }
        finally
        {
            try { tcp.Close(); } catch { }
            lock (_clients)
            {
                _clients.RemoveAll(c => c.Tcp == tcp);
            }
            ClientCountChanged?.Invoke(ClientCount);
        }
    }

    private int ClientCount
    {
        get
        {
            lock (_clients) return _clients.Count(c => c.Authenticated);
        }
    }

    private async Task ReceiveLoopAsync(WsClient client, CancellationToken token)
    {
        while (!token.IsCancellationRequested)
        {
            var frame = await ReadFrameAsync(client.Stream, token);
            if (frame is null) break;
            var (opcode, payload) = frame.Value;

            if (opcode == 0x8) break; // close
            if (opcode == 0x9)
            {
                await client.SendFrameAsync(0xA, payload, token);
                continue;
            }
            if (opcode != 0x1 && opcode != 0x2) continue;

            var text = Encoding.UTF8.GetString(payload);
            using var doc = JsonDocument.Parse(text);
            var type = doc.RootElement.TryGetProperty("type", out var t) ? t.GetString() : null;

            if (!client.Authenticated && type != "hello")
            {
                await client.SendTextAsync(
                    JsonSerializer.Serialize(new { type = "error", message = "auth required" }),
                    token
                );
                break;
            }

            if (type == "hello")
            {
                var tokenValue = doc.RootElement.TryGetProperty("token", out var tv)
                    ? tv.GetString()
                    : "";
                if (tokenValue != _config.Token)
                {
                    await client.SendTextAsync(
                        JsonSerializer.Serialize(new { type = "error", message = "bad token" }),
                        token
                    );
                    break;
                }
                client.Authenticated = true;
                ClientCountChanged?.Invoke(ClientCount);
                await client.SendTextAsync(
                    JsonSerializer.Serialize(new { type = "welcome", version = 1 }),
                    token
                );
                var state = StateProvider?.Invoke();
                if (state is not null)
                {
                    await client.SendTextAsync(SerializeState(state), token);
                }
                continue;
            }

            if (type == "ping")
            {
                await client.SendTextAsync(
                    JsonSerializer.Serialize(new { type = "pong", t = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds() }),
                    token
                );
                continue;
            }

            if (type == "command" && CommandHandler is not null)
            {
                var action = doc.RootElement.TryGetProperty("action", out var a)
                    ? a.GetString() ?? ""
                    : "";
                var position = doc.RootElement.TryGetProperty("positionMs", out var p)
                    ? p.GetInt64()
                    : 0L;
                await CommandHandler(action, position);
                var state = StateProvider?.Invoke();
                if (state is not null)
                {
                    await client.SendTextAsync(SerializeState(state), token);
                }
            }
        }
        await client.SendCloseAsync(token);
    }

    public void BroadcastState(MediaState state)
    {
        var json = SerializeState(state);
        List<WsClient> clients;
        lock (_clients)
        {
            clients = _clients.Where(c => c.Authenticated).ToList();
        }
        foreach (var client in clients)
        {
            _ = client.SendTextAsync(json, CancellationToken.None);
        }
    }

    private static string SerializeState(MediaState s) => JsonSerializer.Serialize(new
    {
        type = "state",
        title = s.Title,
        artist = s.Artist,
        album = s.Album,
        playing = s.Playing,
        positionMs = s.PositionMs,
        durationMs = s.DurationMs,
        sourceApp = s.SourceApp,
        canSeek = s.CanSeek,
    });

    private static async Task<string?> ReadHandshakeKeyAsync(NetworkStream stream, CancellationToken token)
    {
        var buffer = new byte[4096];
        var used = 0;
        while (used < buffer.Length)
        {
            var read = await stream.ReadAsync(buffer.AsMemory(used, buffer.Length - used), token);
            if (read == 0) return null;
            used += read;
            var text = Encoding.ASCII.GetString(buffer, 0, used);
            if (text.Contains("\r\n\r\n"))
            {
                foreach (var line in text.Split("\r\n"))
                {
                    if (line.StartsWith("Sec-WebSocket-Key:", StringComparison.OrdinalIgnoreCase))
                    {
                        return line["Sec-WebSocket-Key:".Length..].Trim();
                    }
                }
                return null;
            }
        }
        return null;
    }

    private static async Task WriteHandshakeAsync(NetworkStream stream, string key)
    {
        var accept = Convert.ToBase64String(
            SHA1.HashData(Encoding.ASCII.GetBytes(key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"))
        );
        var response = "HTTP/1.1 101 Switching Protocols\r\n" +
                       "Upgrade: websocket\r\n" +
                       "Connection: Upgrade\r\n" +
                       $"Sec-WebSocket-Accept: {accept}\r\n\r\n";
        var bytes = Encoding.ASCII.GetBytes(response);
        await stream.WriteAsync(bytes);
    }

    private static async Task<(int opcode, byte[] payload)?> ReadFrameAsync(
        NetworkStream stream,
        CancellationToken token
    )
    {
        var head = new byte[2];
        if (!await ReadExactlyAsync(stream, head, token)) return null;
        var opcode = head[0] & 0x0F;
        var masked = (head[1] & 0x80) != 0;
        long length = head[1] & 0x7F;

        if (length == 126)
        {
            var ext = new byte[2];
            if (!await ReadExactlyAsync(stream, ext, token)) return null;
            length = (ext[0] << 8) | ext[1];
        }
        else if (length == 127)
        {
            var ext = new byte[8];
            if (!await ReadExactlyAsync(stream, ext, token)) return null;
            length = 0;
            for (var i = 0; i < 8; i++) length = (length << 8) | ext[i];
        }

        if (length > 65536) return null;

        var mask = new byte[4];
        if (masked && !await ReadExactlyAsync(stream, mask, token)) return null;

        var payload = new byte[(int)length];
        if (!await ReadExactlyAsync(stream, payload, token)) return null;

        if (masked)
        {
            for (var i = 0; i < payload.Length; i++)
            {
                payload[i] ^= mask[i % 4];
            }
        }
        return (opcode, payload);
    }

    private static async Task<bool> ReadExactlyAsync(
        NetworkStream stream,
        byte[] buffer,
        CancellationToken token
    )
    {
        var offset = 0;
        while (offset < buffer.Length)
        {
            var read = await stream.ReadAsync(buffer.AsMemory(offset, buffer.Length - offset), token);
            if (read == 0) return false;
            offset += read;
        }
        return true;
    }

    public void Stop()
    {
        _cts?.Cancel();
        try { _listener?.Stop(); } catch { }
        lock (_clients)
        {
            foreach (var client in _clients) client.Dispose();
            _clients.Clear();
        }
    }

    public void Dispose() => Stop();
}

public sealed class WsClient : IDisposable
{
    public TcpClient Tcp { get; }
    public NetworkStream Stream { get; }
    public bool Authenticated { get; set; }

    private readonly SemaphoreSlim _sendLock = new(1, 1);

    public WsClient(TcpClient tcp, NetworkStream stream)
    {
        Tcp = tcp;
        Stream = stream;
    }

    public async Task SendTextAsync(string text, CancellationToken token)
    {
        await SendFrameAsync(0x1, Encoding.UTF8.GetBytes(text), token);
    }

    public async Task SendFrameAsync(int opcode, byte[] payload, CancellationToken token)
    {
        await _sendLock.WaitAsync(token);
        try
        {
            using var ms = new MemoryStream();
            ms.WriteByte((byte)(0x80 | opcode));
            if (payload.Length < 126)
            {
                ms.WriteByte((byte)payload.Length);
            }
            else if (payload.Length <= 0xFFFF)
            {
                ms.WriteByte(126);
                ms.WriteByte((byte)(payload.Length >> 8));
                ms.WriteByte((byte)payload.Length);
            }
            else
            {
                ms.WriteByte(127);
                for (var i = 7; i >= 0; i--)
                {
                    ms.WriteByte((byte)((long)payload.Length >> (8 * i)));
                }
            }
            ms.Write(payload);
            var bytes = ms.ToArray();
            await Stream.WriteAsync(bytes, token);
        }
        catch
        {
            // 忽略断线。
        }
        finally
        {
            _sendLock.Release();
        }
    }

    public Task SendCloseAsync(CancellationToken token) =>
        SendFrameAsync(0x8, Array.Empty<byte>(), token);

    public void Dispose()
    {
        try { Stream.Dispose(); } catch { }
        try { Tcp.Close(); } catch { }
    }
}


using Windows.Media.Control;

namespace FlipClockHelper;

public sealed record MediaState(
    string Title,
    string Artist,
    string Album,
    bool Playing,
    long PositionMs,
    long DurationMs,
    string SourceApp,
    bool CanSeek
);

public sealed class MediaWatcher
{
    private GlobalSystemMediaTransportControlsSessionManager? _manager;
    private GlobalSystemMediaTransportControlsSession? _session;
    private System.Threading.Timer? _timer;
    private readonly SemaphoreSlim _refreshLock = new(1, 1);
    private readonly object _sessionGate = new();
    private string _sourceId = "";
    private long _timelineStartMs;

    public event Action<MediaState>? Changed;

    public MediaState Current { get; private set; } =
        new("未在播放", "Windows 媒体会话", "", false, 0, 0, "", false);

    public async Task StartAsync()
    {
        try
        {
            _manager = await GlobalSystemMediaTransportControlsSessionManager.RequestAsync();
            _manager.CurrentSessionChanged += (_, _) => SelectSession();
            _manager.SessionsChanged += (_, _) => SelectSession();
            SelectSession();
            _timer = new System.Threading.Timer(async _ => await PollAsync(), null, 1000, 1000);
        }
        catch (Exception ex)
        {
            Log.Write("SMTC 启动失败: " + ex.Message);
        }
    }

    private void SelectSession()
    {
        try
        {
            lock (_sessionGate)
            {
                var sessions = _manager?.GetSessions();
                var selected = sessions?.FirstOrDefault(s =>
                        s.GetPlaybackInfo().PlaybackStatus ==
                        GlobalSystemMediaTransportControlsSessionPlaybackStatus.Playing)
                    ?? _manager?.GetCurrentSession();

                if (selected is null)
                {
                    if (_session is not null)
                    {
                        Unsubscribe(_session);
                        _session = null;
                    }
                    _sourceId = "";
                    Publish(new MediaState("未在播放", "Windows 媒体会话", "", false, 0, 0, "", false));
                    return;
                }

                if (!ReferenceEquals(selected, _session))
                {
                    if (_session is not null) Unsubscribe(_session);
                    _session = selected;
                    _sourceId = selected.SourceAppUserModelId ?? "";
                    Subscribe(selected);
                }
            }

            _ = RefreshAsync();
        }
        catch (Exception ex)
        {
            Log.Write("选择媒体会话失败: " + ex.Message);
        }
    }

    public async Task HandleCommandAsync(string action, long positionMs)
    {
        var session = _session;
        if (session is null) return;
        long timelineStart;
        lock (_sessionGate)
        {
            session = _session;
            timelineStart = _timelineStartMs;
        }
        if (session is null) return;
        try
        {
            switch (action)
            {
                case "playPause":
                    await session.TryTogglePlayPauseAsync();
                    break;
                case "next":
                    await session.TrySkipNextAsync();
                    break;
                case "previous":
                    await session.TrySkipPreviousAsync();
                    break;
                case "seek":
                    // 状态中的 position 已减去 StartTime；命令要加回去，再转 100ns。
                    await session.TryChangePlaybackPositionAsync(
                        Math.Max(0, positionMs + timelineStart) * 10_000
                    );
                    break;
            }
            await RefreshAsync();
        }
        catch (Exception ex)
        {
            Log.Write("执行媒体命令失败: " + ex.Message);
        }
    }

    private void Subscribe(GlobalSystemMediaTransportControlsSession session)
    {
        session.MediaPropertiesChanged += OnMediaPropertiesChanged;
        session.PlaybackInfoChanged += OnPlaybackInfoChanged;
        session.TimelinePropertiesChanged += OnTimelinePropertiesChanged;
    }

    private void Unsubscribe(GlobalSystemMediaTransportControlsSession session)
    {
        try
        {
            session.MediaPropertiesChanged -= OnMediaPropertiesChanged;
            session.PlaybackInfoChanged -= OnPlaybackInfoChanged;
            session.TimelinePropertiesChanged -= OnTimelinePropertiesChanged;
        }
        catch
        {
            // 会话可能已销毁。
        }
    }

    private async void OnMediaPropertiesChanged(
        GlobalSystemMediaTransportControlsSession sender,
        MediaPropertiesChangedEventArgs args
    ) => await RefreshAsync();

    private async void OnPlaybackInfoChanged(
        GlobalSystemMediaTransportControlsSession sender,
        PlaybackInfoChangedEventArgs args
    ) => await RefreshAsync();

    private async void OnTimelinePropertiesChanged(
        GlobalSystemMediaTransportControlsSession sender,
        TimelinePropertiesChangedEventArgs args
    ) => await RefreshAsync();

    private async Task PollAsync()
    {
        if (_session is null)
        {
            SelectSession();
            return;
        }
        await RefreshAsync();
    }

    private async Task RefreshAsync()
    {
        if (!await _refreshLock.WaitAsync(0)) return;
        try
        {
            GlobalSystemMediaTransportControlsSession? session;
            string sourceId;
            lock (_sessionGate)
            {
                session = _session;
                sourceId = _sourceId;
            }
            if (session is null) return;

            var props = await session.TryGetMediaPropertiesAsync();
            var playback = session.GetPlaybackInfo();
            var timeline = session.GetTimelineProperties();
            lock (_sessionGate)
            {
                _timelineStartMs = (long)timeline.StartTime.TotalMilliseconds;
            }

            var duration = (timeline.EndTime - timeline.StartTime).TotalMilliseconds;
            var position = (timeline.Position - timeline.StartTime).TotalMilliseconds;
            if (duration < 0) duration = 0;
            if (position < 0) position = 0;

            var state = new MediaState(
                Title: props?.Title ?? "未在播放",
                Artist: props?.Artist ?? "",
                Album: props?.AlbumTitle ?? "",
                Playing: playback.PlaybackStatus ==
                    GlobalSystemMediaTransportControlsSessionPlaybackStatus.Playing,
                PositionMs: (long)position,
                DurationMs: (long)duration,
                SourceApp: Path.GetFileName(sourceId),
                CanSeek: playback.Controls?.IsPlaybackPositionEnabled ?? false
            );
            Publish(state);
        }
        catch (Exception ex)
        {
            Log.Write("读取媒体会话失败: " + ex.Message);
        }
        finally
        {
            _refreshLock.Release();
        }
    }

    private void Publish(MediaState state)
    {
        if (state == Current) return;
        Current = state;
        Changed?.Invoke(state);
    }
}



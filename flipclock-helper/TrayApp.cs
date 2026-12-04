using System.Net.NetworkInformation;
using System.Net.Sockets;
using System.Windows.Forms;
using Microsoft.Win32;

namespace FlipClockHelper;

internal sealed class TrayApp : ApplicationContext
{
    private readonly HelperConfig _config;
    private readonly NotifyIcon _icon;
    private readonly ToolStripMenuItem _statusItem;
    private readonly ToolStripMenuItem _codeItem;
    private readonly ToolStripMenuItem _ipItem;
    private readonly ToolStripMenuItem _clientsItem;
    private readonly SynchronizationContext? _ui;
    private readonly WebSocketServer _server;
    private readonly MediaWatcher _watcher;
    private int _clientCount;

    public TrayApp(HelperConfig config)
    {
        _config = config;
        _ui = SynchronizationContext.Current;

        _statusItem = new ToolStripMenuItem("状态：启动中…") { Enabled = false };
        _clientsItem = new ToolStripMenuItem("已连接：0 台") { Enabled = false };
        _codeItem = new ToolStripMenuItem($"配对码：{_config.Token}（点击复制）");
        _codeItem.Click += (_, _) => CopyToClipboard(_config.Token, "配对码已复制");

        _ipItem = new ToolStripMenuItem($"本机：{GetLanIp()}:{_config.Port}（点击复制）");
        _ipItem.Click += (_, _) =>
            CopyToClipboard($"ws://{GetLanIp()}:{_config.Port}/", "地址已复制");

        var fftItem = new ToolStripMenuItem("发送真实频谱（暂未实现）")
        {
            Enabled = false,
            Checked = false,
        };

        var autoStartItem = new ToolStripMenuItem("开机自动启动")
        {
            CheckOnClick = true,
            Checked = IsAutoStartEnabled(),
        };
        autoStartItem.Click += (_, _) => SetAutoStart(autoStartItem.Checked);

        var logItem = new ToolStripMenuItem("打开日志目录");
        logItem.Click += (_, _) =>
        {
            var dir = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
                "FlipClock"
            );
            Directory.CreateDirectory(dir);
            System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo
            {
                FileName = dir,
                UseShellExecute = true,
            });
        };

        var exitItem = new ToolStripMenuItem("退出");
        exitItem.Click += (_, _) => ExitApp();

        var menu = new ContextMenuStrip();
        menu.Items.Add(_statusItem);
        menu.Items.Add(_clientsItem);
        menu.Items.Add(new ToolStripSeparator());
        menu.Items.Add(_codeItem);
        menu.Items.Add(_ipItem);
        menu.Items.Add(new ToolStripSeparator());
        menu.Items.Add(fftItem);
        menu.Items.Add(autoStartItem);
        menu.Items.Add(logItem);
        menu.Items.Add(new ToolStripSeparator());
        menu.Items.Add(exitItem);

        _icon = new NotifyIcon
        {
            Icon = SystemIcons.Application,
            Text = "FlipClock 助手 · 启动中",
            Visible = true,
            ContextMenuStrip = menu,
        };
        _icon.DoubleClick += (_, _) => CopyToClipboard(_config.Token, "配对码已复制");

        _watcher = new MediaWatcher();
        _watcher.Changed += state =>
        {
            _server.BroadcastState(state);
            PostUi(() => UpdateStatus(state));
        };

        _server = new WebSocketServer(_config)
        {
            StateProvider = () => _watcher.Current,
            CommandHandler = (action, position) => _watcher.HandleCommandAsync(action, position),
        };
        _server.ClientCountChanged += count =>
        {
            PostUi(() =>
            {
                _clientsItem.Text = $"已连接：{count} 台";
                _icon.Text = count > 0 ? $"FlipClock 助手 · {count} 台已连接" : "FlipClock 助手 · 等待连接";
                if (count > _clientCount)
                {
                    _icon.ShowBalloonTip(
                        2000,
                        "FlipClock",
                        "手机已连接到 Windows 助手",
                        ToolTipIcon.Info
                    );
                }
                _clientCount = count;
            });
        };

        try
        {
            _server.Start();
            _ = _watcher.StartAsync();
            _statusItem.Text = "状态：等待手机连接";
            Log.Write("助手启动");
        }
        catch (Exception ex)
        {
            Log.Write("助手启动失败: " + ex.Message);
            _statusItem.Text = "启动失败：" + ex.Message;
            _icon.ShowBalloonTip(
                4000,
                "FlipClock 助手",
                "启动失败：" + ex.Message + "\n请检查端口是否被占用。",
                ToolTipIcon.Error
            );
        }
    }

    private void UpdateStatus(MediaState state)
    {
        var title = string.IsNullOrWhiteSpace(state.Title) ? "未在播放" : state.Title;
        _statusItem.Text = $"播放：{title}";
    }

    private void PostUi(Action action)
    {
        if (_ui is null) action();
        else _ui.Post(_ => action(), null);
    }

    private void CopyToClipboard(string text, string tip)
    {
        try
        {
            Clipboard.SetText(text);
            _icon.ShowBalloonTip(1200, "FlipClock", tip, ToolTipIcon.Info);
        }
        catch
        {
            _icon.ShowBalloonTip(1200, "FlipClock", text, ToolTipIcon.Info);
        }
    }

    private static string GetLanIp()
    {
        try
        {
            foreach (var nic in NetworkInterface.GetAllNetworkInterfaces())
            {
                if (nic.OperationalStatus != OperationalStatus.Up) continue;
                if (nic.NetworkInterfaceType is NetworkInterfaceType.Loopback
                    or NetworkInterfaceType.Tunnel) continue;
                foreach (var addr in nic.GetIPProperties().UnicastAddresses)
                {
                    if (addr.Address.AddressFamily == AddressFamily.InterNetwork &&
                        !addr.Address.ToString().StartsWith("169.254"))
                    {
                        return addr.Address.ToString();
                    }
                }
            }
        }
        catch
        {
            // 无网络时返回本机。
        }
        return "127.0.0.1";
    }

    private static bool IsAutoStartEnabled()
    {
        try
        {
            using var key = Registry.CurrentUser.OpenSubKey(
                @"Software\Microsoft\Windows\CurrentVersion\Run",
                false
            );
            return key?.GetValue("FlipClockHelper") is string s &&
                   s.Contains("FlipClockHelper", StringComparison.OrdinalIgnoreCase);
        }
        catch
        {
            return false;
        }
    }

    private static void SetAutoStart(bool enabled)
    {
        try
        {
            using var key = Registry.CurrentUser.OpenSubKey(
                @"Software\Microsoft\Windows\CurrentVersion\Run",
                true
            );
            if (key is null) return;
            if (enabled)
            {
                key.SetValue(
                    "FlipClockHelper",
                    $"\"{Environment.ProcessPath}\""
                );
            }
            else
            {
                key.DeleteValue("FlipClockHelper", false);
            }
        }
        catch
        {
            // 注册表被限制时不阻止运行。
        }
    }

    private void ExitApp()
    {
        _server.Stop();
        _icon.Visible = false;
        _icon.Dispose();
        ExitThread();
    }
}

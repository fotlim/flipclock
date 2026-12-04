using System.Security.Cryptography;
using System.Text.Json;

namespace FlipClockHelper;

public sealed class HelperConfig
{
    public string Token { get; set; } = "";
    public int Port { get; set; } = 47823;
    public bool AutoStart { get; set; }
    public bool SendFft { get; set; }

    private static string Dir =>
        Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "FlipClock");

    private static string FilePath => Path.Combine(Dir, "config.json");

    public static HelperConfig Load()
    {
        try
        {
            if (File.Exists(FilePath))
            {
                var json = File.ReadAllText(FilePath);
                var cfg = JsonSerializer.Deserialize<HelperConfig>(json);
                if (cfg is not null && !string.IsNullOrWhiteSpace(cfg.Token))
                {
                    if (cfg.Port is < 1 or > 65535) cfg.Port = 47823;
                    return cfg;
                }
            }
        }
        catch
        {
            // 配置损坏时回退到默认。
        }

        var created = new HelperConfig
        {
            Token = RandomNumberGenerator.GetInt32(100000, 999999).ToString(),
        };
        created.Save();
        return created;
    }

    public void Save()
    {
        try
        {
            Directory.CreateDirectory(Dir);
            File.WriteAllText(
                FilePath,
                JsonSerializer.Serialize(this, new JsonSerializerOptions { WriteIndented = true })
            );
        }
        catch
        {
            // 忽略磁盘错误，保持内存配置可用。
        }
    }
}

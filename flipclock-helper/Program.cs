using System.Windows.Forms;

namespace FlipClockHelper;

internal static class Program
{
    [STAThread]
    private static void Main()
    {
        using var mutex = new Mutex(true, "Global\\FlipClockHelper", out var created);
        if (!created)
        {
            return;
        }

        ApplicationConfiguration.Initialize();
        var config = HelperConfig.Load();
        Application.Run(new TrayApp(config));
    }
}

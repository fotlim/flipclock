param(
  [Parameter(Mandatory=$true)][string]$Url,
  [Parameter(Mandatory=$true)][string]$Out,
  [int]$Width = 2400,
  [int]$Height = 1080
)

$ErrorActionPreference = "Stop"

# Create a fresh tab in the already-running CDP Chrome instance.
$encoded = [uri]::EscapeDataString($Url)
$tab = Invoke-RestMethod -Method Put "http://127.0.0.1:9222/json/new?$encoded"
$wsUrl = $tab.webSocketDebuggerUrl

$ws = [System.Net.WebSockets.ClientWebSocket]::new()
$ws.ConnectAsync([Uri]$wsUrl, [Threading.CancellationToken]::None).Wait()

$nextId = 0
function Send-Cdp {
  param([string]$Method, $Params = @{})
  $script:nextId++
  $id = $script:nextId
  $payload = @{ id = $id; method = $Method; params = $Params } | ConvertTo-Json -Compress -Depth 20
  $bytes = [Text.Encoding]::UTF8.GetBytes($payload)
  $seg = [ArraySegment[byte]]::new($bytes)
  $ws.SendAsync($seg, [System.Net.WebSockets.WebSocketMessageType]::Text, $true, [Threading.CancellationToken]::None).Wait()

  while ($true) {
    $ms = [IO.MemoryStream]::new()
    do {
      $buf = New-Object byte[] 1048576
      $recvSeg = [ArraySegment[byte]]::new($buf)
      $recv = $ws.ReceiveAsync($recvSeg, [Threading.CancellationToken]::None).Result
      $ms.Write($buf, 0, $recv.Count)
    } while (-not $recv.EndOfMessage)
    $text = [Text.Encoding]::UTF8.GetString($ms.ToArray())
    $msg = $text | ConvertFrom-Json
    if ($msg.id -eq $id) {
      if ($msg.error) { throw ($msg.error | ConvertTo-Json -Compress) }
      return $msg.result
    }
  }
}

try {
  Send-Cdp "Page.enable" | Out-Null
  Send-Cdp "Emulation.setDeviceMetricsOverride" @{ width = $Width; height = $Height; deviceScaleFactor = 1; mobile = $false } | Out-Null
  Send-Cdp "Page.navigate" @{ url = $Url } | Out-Null
  Start-Sleep -Milliseconds 1200
  $shot = Send-Cdp "Page.captureScreenshot" @{ format = "png"; fromSurface = $true; captureBeyondViewport = $false }
  [IO.File]::WriteAllBytes($Out, [Convert]::FromBase64String($shot.data))
  Write-Output "OK $Out"
}
finally {
  try { $ws.Dispose() } catch {}
  try { Invoke-RestMethod "http://127.0.0.1:9222/json/close/$($tab.id)" | Out-Null } catch {}
}
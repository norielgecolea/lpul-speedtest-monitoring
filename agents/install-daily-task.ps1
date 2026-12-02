param(
    [string]$Time = "06:00",
    [string]$TaskName = "LPU Internet Speedtest"
)

$ErrorActionPreference = "Stop"

if ($Time -notmatch '^\d{2}:\d{2}$') {
    throw "Time must look like 06:00"
}

$script = Join-Path $PSScriptRoot "post-speedtest.ps1"
if (-not (Test-Path $script)) {
    throw "Missing $script"
}

$action = New-ScheduledTaskAction -Execute "powershell.exe" -Argument "-NoProfile -WindowStyle Hidden -ExecutionPolicy Bypass -File `"$script`""
$trigger = New-ScheduledTaskTrigger -Daily -At $Time
Register-ScheduledTask -TaskName $TaskName -Action $action -Trigger $trigger -Force | Out-Null
Write-Host "Scheduled '$TaskName' every day at $Time on this PC's local clock."
Write-Host "The task runs $script and reads agent.env beside it."

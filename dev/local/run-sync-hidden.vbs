Set shell = CreateObject("WScript.Shell")
script = "D:\GitHub\kovian\dev\local\sync-kovian.ps1"
command = "powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File " & Chr(34) & script & Chr(34)
shell.Run command, 0, False
Set shell = Nothing

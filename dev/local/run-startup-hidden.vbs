Set shell = CreateObject("WScript.Shell")
shell.Run "powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File ""D:\GitHub\kovian\dev\local\start-kovian-on-login-v2.ps1""", 0, False
Set shell = Nothing
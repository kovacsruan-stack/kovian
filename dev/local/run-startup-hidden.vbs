Set shell = CreateObject("WScript.Shell")
shell.Run "powershell.exe -NoProfile -NonInteractive -ExecutionPolicy Bypass -File ""D:\GitHub\kovian\dev\local\start-kovian-on-login.ps1""", 0, False
Set shell = Nothing

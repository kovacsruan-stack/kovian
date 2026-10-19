@ECHO OFF
SETLOCAL EnableDelayedExpansion
SET "MAVEN_DIST_CMD=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.12\6068d197\bin\mvn.cmd"
IF EXIST "%MAVEN_DIST_CMD%" (
  CALL "%MAVEN_DIST_CMD%" %*
  EXIT /B !ERRORLEVEL!
)
FOR /D %%D IN ("%USERPROFILE%\.m2\wrapper\dists\apache-maven-*") DO (
  FOR /D %%H IN ("%%D\*") DO (
    IF EXIST "%%H\bin\mvn.cmd" (
      CALL "%%H\bin\mvn.cmd" %*
      EXIT /B !ERRORLEVEL!
    )
  )
)
CALL mvn %*
EXIT /B !ERRORLEVEL!
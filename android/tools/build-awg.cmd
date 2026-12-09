@echo off
rem Builds wireproxy-awg (AmneziaWG userspace client exposing SOCKS5) for Windows x64, Android arm64 and armv7.
rem Settings: GOZAR_ENV = optional .cmd that puts JDK / Android SDK / NDK / Go / Gradle on PATH;
rem           GOZAR_SRC = folder for the upstream sources and outputs (default: "src" next to this script).
if defined GOZAR_ENV call "%GOZAR_ENV%"
if not defined GOZAR_SRC set "GOZAR_SRC=%~dp0src"
cd /d %GOZAR_SRC%\wireproxy-awg || exit /b 1
git rev-parse HEAD
rem Android's seccomp filter kills the process on the landlock syscalls on some phones (SIGSYS): skip landlock there
git apply --check "%~dp0wireproxy-awg-no-landlock.patch" 2>nul && git apply "%~dp0wireproxy-awg-no-landlock.patch"
rem pin the Go toolchain to the version go.mod names (a newer Go broke psiphon's vendored TLS fork)
set GOTOOLCHAIN=go1.26.3
set GOPROXY=https://goproxy.cn,https://goproxy.io,direct
set CGO_ENABLED=0
if not exist %GOZAR_SRC%\awg-out mkdir %GOZAR_SRC%\awg-out
set GOOS=windows
set GOARCH=amd64
go build -trimpath -ldflags "-s -w" -o %GOZAR_SRC%\awg-out\awg-proxy.exe ./cmd/wireproxy || exit /b 1
rem GOOS=android, not linux: a linux build opens a netlink route socket that Android refuses
rem ("Unable to update bind: permission denied"). android/arm needs cgo, so armv7 uses the NDK clang.
set GOOS=android
set GOARCH=arm64
go build -trimpath -ldflags "-s -w" -o %GOZAR_SRC%\awg-out\awg-proxy-arm64 ./cmd/wireproxy || exit /b 1
set GOARCH=arm
set GOARM=7
set CGO_ENABLED=1
set "CC=%ANDROID_NDK_HOME%\toolchains\llvm\prebuilt\windows-x86_64\bin\armv7a-linux-androideabi26-clang.cmd"
go build -trimpath -ldflags "-s -w" -o %GOZAR_SRC%\awg-out\awg-proxy-armv7 ./cmd/wireproxy || exit /b 1
set CGO_ENABLED=0
set CC=
for %%f in (%GOZAR_SRC%\awg-out\awg-proxy.exe %GOZAR_SRC%\awg-out\awg-proxy-arm64 %GOZAR_SRC%\awg-out\awg-proxy-armv7) do certutil -hashfile %%f SHA256 | findstr /v "hash CertUtil"
echo BUILD_OK
pause

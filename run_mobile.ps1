# VoltWatch Build & Run Script
# Automates the build and USB installation process

$ADB_PATH = "C:\Users\iamra\AppData\Local\Android\Sdk\platform-tools\adb.exe"

Write-Host "--- VoltWatch Mobile Deployment ---" -ForegroundColor Cyan

# 1. Check for connected devices
$devices = & $ADB_PATH devices | Select-String "device$"
if (-not $devices) {
    Write-Host "Error: No Android device detected via USB. Please check your connection and USB Debugging settings." -ForegroundColor Red
    exit 1
}

Write-Host "Device detected: $($devices[0])" -ForegroundColor Green

# 2. Build and Install
Write-Host "Building and installing APK..." -ForegroundColor Yellow
./gradlew.bat installDebug

if ($LASTEXITCODE -eq 0) {
    Write-Host "Installation successful!" -ForegroundColor Green
    
    # 3. Launch the app
    Write-Host "Launching VoltWatch..." -ForegroundColor Yellow
    & $ADB_PATH shell am start -n com.voltwatch/com.voltwatch.MainActivity
} else {
    Write-Host "Build/Installation failed. Check the errors above." -ForegroundColor Red
    exit 1
}

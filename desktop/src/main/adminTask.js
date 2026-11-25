'use strict';

// "Run as administrator without asking again": one UAC prompt registers a Windows scheduled task
// (run level Highest, this user, interactive) that starts the installed GozarVpn.exe. A normal
// launch then starts that task and exits, so TUN works without a UAC prompt each time.
// Only for an install under Program Files: there only an administrator can replace the exe. A copy
// in a user-writable folder (portable, per-user install) could be swapped by any program, which
// would then get administrator rights through the task.

const { execFile } = require('child_process');
const path = require('path');

const TASK = 'GozarVpn (admin)';
const FROM_TASK = '--from-admin-task';

function run(file, args) {
  return new Promise((resolve) => {
    execFile(file, args, { windowsHide: true }, (err, stdout, stderr) => resolve({ ok: !err, out: String(stdout || '') + String(stderr || '') }));
  });
}

/** Why the task cannot be used for this copy, or null when it can. */
function unsupportedReason() {
  if (process.platform !== 'win32') return 'فقط در ویندوز';
  if (process.env.PORTABLE_EXECUTABLE_DIR) return 'نسخه‌ی پرتابل از پوشه‌ای اجرا می‌شود که هر برنامه‌ای می‌تواند فایلش را عوض کند؛ این گزینه فقط برای نسخه‌ی نصب‌شده در Program Files است.';
  const exe = path.resolve(process.execPath).toLowerCase();
  const roots = [process.env.ProgramFiles, process.env['ProgramFiles(x86)'], process.env.ProgramW6432]
    .filter(Boolean).map((r) => path.resolve(r).toLowerCase() + path.sep);
  if (!roots.some((r) => exe.startsWith(r))) return 'برنامه در Program Files نصب نشده؛ در پوشه‌ی فعلی هر برنامه‌ای می‌تواند فایل GozarVpn.exe را عوض کند. برای این گزینه، برنامه را «برای همه‌ی کاربران» نصب کنید.';
  return null;
}

async function exists() {
  return (await run('schtasks', ['/query', '/tn', TASK])).ok;
}

const ps = (script) => ['-NoProfile', '-NonInteractive', '-EncodedCommand', Buffer.from(script, 'utf16le').toString('base64')];
const q = (s) => `'${String(s).replace(/'/g, "''")}'`;

/** Runs a PowerShell script as administrator: directly when already elevated, else through one UAC prompt. */
async function runElevated(script, elevated) {
  if (elevated) return run('powershell', ps(script));
  const outer = `Start-Process -FilePath powershell -Verb RunAs -Wait -WindowStyle Hidden -ArgumentList ${ps(script).map(q).join(',')}`;
  return run('powershell', ['-NoProfile', '-NonInteractive', '-Command', outer]);
}

/** Registers the task for the exact installed exe (one fixed argument); true when it now exists. */
async function register(elevated) {
  const reason = unsupportedReason();
  if (reason) throw new Error(reason);
  const user = `${process.env.USERDOMAIN || '.'}\\${process.env.USERNAME}`;
  const script = [
    `$a = New-ScheduledTaskAction -Execute ${q(process.execPath)} -Argument ${q(FROM_TASK)} -WorkingDirectory ${q(path.dirname(process.execPath))}`,
    `$p = New-ScheduledTaskPrincipal -UserId ${q(user)} -LogonType Interactive -RunLevel Highest`,
    '$s = New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -ExecutionTimeLimit 0 -MultipleInstances IgnoreNew',
    `Register-ScheduledTask -TaskName ${q(TASK)} -Action $a -Principal $p -Settings $s -Force | Out-Null`,
  ].join('; ');
  await runElevated(script, elevated);
  return exists();
}

/** Removes the task; true when it is gone. */
async function unregister(elevated) {
  if (!(await exists())) return true;
  await runElevated(`Unregister-ScheduledTask -TaskName ${q(TASK)} -Confirm:$false`, elevated);
  return !(await exists());
}

/** Starts the elevated copy through the task (no UAC prompt). */
async function start() {
  return (await run('schtasks', ['/run', '/tn', TASK])).ok;
}

module.exports = { TASK, FROM_TASK, unsupportedReason, exists, register, unregister, start };

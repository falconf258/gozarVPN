; Removes the "always run as administrator" task (see src/main/adminTask.js) on uninstall.
!macro customUnInstall
  nsExec::Exec 'schtasks /delete /tn "GozarVpn (admin)" /f'
!macroend

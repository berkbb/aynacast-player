# Privacy rules

- Network use: the local network (AirPlay sessions, mDNS advertising, `_dacp._tcp` lookup of the
  sender during an audio-only session, on the network and by a DNS question to the sender's own
  address on port 5353) and GitHub for the update check and download. Nothing else.
- No analytics, crash reporting or tracking SDKs.
- Remote-control commands go only to the address the current stream comes from, never to an
  address named in a request. The sender's `DACP-ID` and `Active-Remote` values are checked against
  their own alphabet before they are used in a request.
- Paired devices and the receiver's identity are stored on the TV only.
- Repository hygiene: no personal data, no keystores or passwords; the release keystore stays in
  `~/.signing/` with its password in the macOS Keychain, or in the git-ignored
  `keystore.properties` / `AYNACAST_*` environment variables.
- Test fixtures use made-up names, addresses and keys.

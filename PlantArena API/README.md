# PlantArena API — Bruno collection

This folder contains 54 distinct API operations and 89 request files, including role-specific copies where the API has different access rules.

## Setup

1. Open this folder as a Bruno collection and select the Local environment.
2. Set `adminUserId`, `moderatorUserId`, and the three `userId` slots to existing active user UUIDs. X-Demo-User-Id is not a token; roles are loaded from identity-service.
3. Run Guest sessions / Create guest session, copy `token` into `guestToken`, then use Guest variants under Feed and Voting. Guest votes are limited to global windows.
4. Fill `tournamentId`, `plantId`, `assetId`, `tagId`, `windowId`, `entryId`, `clusterId`, and `invitationId` from responses before sending dependent requests.
5. Provide `imageFilePath` for Files / Upload image. Use a JPEG/PNG file under the 10 MiB and 20-megapixel limits.

Edit variables in the selected Local environment, which overrides collection defaults. Repeated variables are commented slots: exactly one slot per name is enabled. Fill each slot once, then switch the enabled slot when moving to another user or resource.

`userId` is the same person throughout profile updates, uploads, plant submissions, invitations, and voting. A user UUID needs to be copied into only one slot, regardless of that person's role in a request. Administrative user lookups and invitations also target the selected `userId`; role grant/revoke requests target `moderatorUserId`. Organizer requests use `moderatorUserId`, since the moderator creates the demo tournament. For an administrator-created tournament, use the Admin request variants.

`assetId` is the uploaded image ID used for download, deletion, and plant submission. Keep resource slots separate from actor slots: when voting, `userId` selects the voter and `entryId` selects another user's entry.

## Demo

Step-by-step demo: [`../docs/demo/bruno-demo.md`](../docs/demo/bruno-demo.md).

The current API has no Bearer/JWT auth. Internal demo jobs exist only in dev/test. Docker Compose enables `dev` for tournaments-service, so Demo jobs requests are available to an administrator or moderator.

Optional query parameters are visible and disabled in request definitions. Tournament status supports DRAFT, REGISTRATION_OPEN, RUNNING, FINISHED, and CANCELLED. Global final leaderboard scope is FINAL. Response examples use ROUND_ELIMINATION and the default global durations of 24 hours for qualification and 6 hours for final windows.

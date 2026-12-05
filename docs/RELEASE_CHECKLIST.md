# Release checklist

## Ready locally

- [x] Public name, namespace, block names, author, MIT license, purple icon and GitHub metadata.
- [x] Portable Java 21 / Gradle build with pinned mod dependencies and wrapper checksum.
- [x] Recipes and recipe-book unlocks.
- [x] English localization and 21 Ponder scenes.
- [x] Dedicated-server and real two-client localhost multiplayer validation.
- [x] README, contribution guide, credits, changelog, listing copy and draft 0.1.0 notes.
- [x] Build workflow and bug/feature templates prepared.

## Repository

- [x] Source pushed to mouse0270/create-vector-controls.
- [x] GitHub Actions build passes on Linux and Windows. [First clean-run evidence](https://github.com/mouse0270/create-vector-controls/actions/runs/47552293611).
- [x] Repository description, issues and source license visible.

## Before publishing the first beta

- [x] mouse0270 manually reviews the latest Ponder scenes and underwater finishes.
- [x] Confirm release version 0.1.0 and first-beta label.
- [x] Build the final release commit and verify only the production JAR is attached.
- [x] Generate and verify SHA256SUMS.txt for that exact JAR.
- [ ] Review dependency declarations and client/server requirements on the chosen hosting service.
- [ ] Finalize screenshots and known limitations in the listing.
- [x] Create the v0.1.0 tag and publish the beta release after final review.
- [x] Mark the changelog entry released and replace the README's unpublished status.

Published the reviewed [0.1.0 beta](https://github.com/mouse0270/create-vector-controls/releases/tag/v0.1.0) on 2026-12-05 from `fab37f5`. No workflow publishes automatically. Remaining hosting/listing tasks apply to additional distribution on CurseForge or Modrinth.

## Further confidence testing

These remain separate from the completed local two-client check: internet latency/packet loss, prolonged flight and load tests, wider modpack/shader combinations, and additional translations. Keep unsupported or untested combinations explicit in the release description.



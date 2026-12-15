<p align="center">
  <img src="docs/images/banner.jpg" alt="uxmHeads: players' faces drawn in chat" width="100%">
</p>

<p align="center">
  <a href="https://github.com/UXPLIMA/uxm-heads/releases/latest"><img alt="Release" src="https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fraw.githubusercontent.com%2FUXPLIMA%2Fuxm-heads%2Fmain%2F.release-please-manifest.json&query=%24%5B%27.%27%5D&label=release&prefix=v&color=4c9a2a"></a>
  <a href="https://github.com/UXPLIMA/uxm-heads/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/UXPLIMA/uxm-heads/actions/workflows/ci.yml/badge.svg"></a>
  <img alt="Paper | Folia 26.2+" src="https://img.shields.io/badge/Paper%20%7C%20Folia-26.2%2B-62b47a">
  <img alt="GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-blue">
</p>

**uxmHeads** draws players' faces in chat: eight rows of coloured characters, one per chat line, taken from the
player's skin. It greets a player with their face when they join and gives every other plugin the rows through
PlaceholderAPI. The welcome and every line a player reads are plain files, in seven languages.

One jar, nothing else required.

**[Download](https://github.com/UXPLIMA/uxm-heads/releases/latest)** ·
**[Manual](https://docs.uxplima.com/minecraft/plugins/uxmheads)** ·
**[Report a bug](https://github.com/UXPLIMA/uxm-heads/issues)**

## What it does

### A face in the welcome

<img src="docs/images/welcome.jpg" alt="Chat with an eight by eight face drawn beside a welcome back message" width="100%">

A joining player gets a welcome with their face beside it: one set of lines for a first join, another for the
rest. `<face:1>` to `<face:8>` place the rows anywhere in a line, so the welcome can say anything.

### From any skin

The face is the 8 by 8 face square of the skin, with the hat layer drawn over it. Skins are fetched only from hosts
you list, kept on disk, and read from there next time. A server that lets players in without an account finds the
skin of their name; a player with none wears Steve. A Bedrock player sees the face in the sixteen chat colours their
client has.

### In every other plugin

`%uxmheads_face_<row>%` and `%uxmheads_face_<row>_<name>%` give a row of a face to scoreboards, holograms, tab and
chat formats, and a legacy form serves plugins that read section-sign colours. `%uxmheads_head%` is the small head
the client draws itself, one line high.

## Install

Download `uxmHeads-<version>.jar` from the [latest release](https://github.com/UXPLIMA/uxm-heads/releases/latest),
check it against `SHA256SUMS`, put it in `plugins/` and start the server. Paper or Folia 26.2 or later, Java 25.
More in [the manual](https://docs.uxplima.com/minecraft/plugins/uxmheads).

## Build

```sh
./gradlew build       # format check, static analysis, the shaded jar and its check
./gradlew runServer   # a local Paper server with the plugin
```

More in [docs/README.md](docs/README.md). Every picture on this page was taken in game on a test server.

By [UXPLIMA](https://github.com/UXPLIMA) · GPL-3.0

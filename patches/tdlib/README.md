# TDLib of PlumaGram

`libtdjni.so` in the releases is TDLib [d18edaa](https://github.com/tdlib/td/commit/d18edaa2992e9caf2968d44b5fb8bec52ebd1e66) with `layer-239-round-video-shapes.patch`:
API layer 239, and `videoNote` gets `frame_width`, `frame_height` and `display_events` (the shapes of a round video and the places of its two cameras over time).

`TdApi.java.patch` is the matching change of `tdlib/src/main/java/org/drinkless/tdlib/TdApi.java` (the submodule TGX-Android/tdlib).

Both sides carry one version mark, the app refuses to start if they differ: build and generate the sources with
`-DTD_GIT_COMMIT_HASH=d18edaa2992e9caf2968d44b5fb8bec52ebd1e66-239`.

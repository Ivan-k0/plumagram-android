#!/usr/bin/env bash
# TGx101: builds tgx101-rust (tinyasr + tinylid) as lib/<abi>/libtgx101rust.a — one pre-linked object with only
# tinyasr_* / tinylid_* global, so Rust's standard library can't clash with anything in tgxjni. After the scheme of
# the reference's prebuild/build_rust_bundle.sh. Needs rustup (Homebrew: brew install rustup) and the NDK.
#
#   ./build.sh                 (ABIS="arm64-v8a" ./build.sh for one ABI)
set -Eeuo pipefail
here=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
root=$(cd "$here/../../.." && pwd)
export PATH="/opt/homebrew/opt/rustup/bin:$HOME/.cargo/bin:$PATH"
ABIS=${ABIS:-"arm64-v8a armeabi-v7a x86 x86_64"}
API=21
ndk_version=$(grep '^version.ndk_primary=' "$root/version.properties" | cut -d= -f2)
NDK=${ANDROID_NDK_HOME:-"$HOME/Library/Android/sdk/ndk/$ndk_version"}
TC="$NDK/toolchains/llvm/prebuilt/darwin-x86_64"
[ -d "$TC" ] || TC=$(ls -d "$NDK"/toolchains/llvm/prebuilt/* | head -1)
lld="$TC/bin/ld.lld"; objcopy="$TC/bin/llvm-objcopy"; ar="$TC/bin/llvm-ar"
cd "$here"
export CARGO_TARGET_DIR="$here/target" CARGO_INCREMENTAL=0 SOURCE_DATE_EPOCH=1 TZ=UTC LC_ALL=C
sysroot=$(rustup run "$(grep channel rust-toolchain.toml | cut -d'"' -f2)" rustc --print sysroot)
for abi in $ABIS; do
  case "$abi" in
    arm64-v8a) target=aarch64-linux-android; triple=$target ;;
    armeabi-v7a) target=armv7-linux-androideabi; triple=armv7a-linux-androideabi ;;
    x86) target=i686-linux-android; triple=$target ;;
    x86_64) target=x86_64-linux-android; triple=$target ;;
  esac
  flags="--remap-path-prefix=$root=/tgx --remap-path-prefix=$sysroot=/rust-sysroot -Cdebuginfo=0"
  [ "$abi" = armeabi-v7a ] && flags="$flags -Ctarget-feature=+neon"
  key=$(printf '%s' "$target" | tr '[:lower:]-' '[:upper:]_')
  export RUSTFLAGS="$flags" "CARGO_TARGET_${key}_LINKER=$TC/bin/${triple}${API}-clang"
  echo "== $abi ($target)"
  cargo build --lib --release --target "$target"
  out="$here/lib/$abi"; mkdir -p "$out"
  obj="$CARGO_TARGET_DIR/$target/release/tgx101rust.o"
  "$lld" -r --whole-archive "$CARGO_TARGET_DIR/$target/release/libtgx101rust.a" -o "$obj"
  "$objcopy" --wildcard --keep-global-symbol='tinyasr_*' --keep-global-symbol='tinylid_*' "$obj"
  rm -f "$out/libtgx101rust.a"
  "$ar" rcD "$out/libtgx101rust.a" "$obj"
  echo "   $(wc -c < "$out/libtgx101rust.a" | tr -d ' ') bytes"
done

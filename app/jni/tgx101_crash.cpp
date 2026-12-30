/*
 * This file is a part of PlumaGram
 * Copyright © 2026 1vank0 (https://github.com/Ivan-k0/plumagram-android)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// (Redmi Note 8 Pro, Android 11, reports of 2026-12-26 and 2026-12-30: «reason 5 status 6» and nothing else): up to
// Android 11 an app is not told where its native code fell. The place is written down here, at the moment of the crash:
// the signal, the thread and the addresses inside the libraries. Nothing of the user's data is written.
// Only system calls and static memory are used: the process may be broken in any way.

#include <jni.h>
#include <string>
#include <fcntl.h>
#include <signal.h>
#include <stdint.h>
#include <string.h>
#include <sys/prctl.h>
#include <sys/syscall.h>
#include <sys/ucontext.h>
#include <unistd.h>
#include <unwind.h>

#include "bridge.h"

namespace {

const int SIGNALS[] = {SIGABRT, SIGSEGV, SIGBUS, SIGILL, SIGFPE};
const int SIGNAL_COUNT = sizeof(SIGNALS) / sizeof(SIGNALS[0]);
const int MAX_FRAMES = 40, MAX_NAME = 96;

struct sigaction previous[SIGNAL_COUNT];
char path[512];
volatile int written = 0;

uintptr_t frames[MAX_FRAMES];
int frameCount = 0;
uintptr_t places[MAX_FRAMES];
char names[MAX_FRAMES][MAX_NAME];

char out[512];
size_t outSize = 0;

void put (const char *s) {
  while (*s != 0 && outSize < sizeof(out)) out[outSize++] = *s++;
}

void putNumber (uintptr_t value, unsigned base) {
  char digits[24];
  int n = 0;
  do {
    digits[n++] = "0123456789abcdef"[value % base];
    value /= base;
  } while (value != 0);
  while (n > 0 && outSize < sizeof(out)) out[outSize++] = digits[--n];
}

void flushLine (int fd) {
  size_t done = 0;
  while (done < outSize) {
    ssize_t n = write(fd, out + done, outSize - done);
    if (n <= 0) break;
    done += (size_t) n;
  }
  outSize = 0;
}

void addFrame (uintptr_t pc) {
  if (pc != 0 && frameCount < MAX_FRAMES) frames[frameCount++] = pc;
}

_Unwind_Reason_Code onFrame (struct _Unwind_Context *context, void *) {
  addFrame((uintptr_t) _Unwind_GetIP(context));
  return frameCount < MAX_FRAMES ? _URC_NO_REASON : _URC_END_OF_STACK;
}

// One line of /proc/self/maps: «start-end perms offset dev inode path»
void onMapLine (const char *line) {
  uintptr_t v[3] = {0, 0, 0};
  const char *p = line;
  bool executable = false;
  for (int field = 0; field < 3; field++) {
    for (; *p != 0; p++) {
      int d = *p >= '0' && *p <= '9' ? *p - '0' : *p >= 'a' && *p <= 'f' ? *p - 'a' + 10 : -1;
      if (d == -1) break;
      v[field] = v[field] * 16 + (uintptr_t) d;
    }
    if (*p == 0) return;
    p++;
    if (field == 1) { // «r-xp »
      for (; *p != 0 && *p != ' '; p++) if (*p == 'x') executable = true;
      if (*p == 0) return;
      p++;
    }
  }
  if (!executable) return;
  const char *name = strchr(p, '/');
  if (name == nullptr) name = strchr(p, '[');
  if (name == nullptr) name = "?";
  size_t length = strlen(name);
  if (length >= (size_t) MAX_NAME) name += length - MAX_NAME + 1;
  for (int i = 0; i < frameCount; i++) {
    if (frames[i] >= v[0] && frames[i] < v[1]) {
      places[i] = frames[i] - v[0] + v[2];
      strncpy(names[i], name, MAX_NAME - 1);
    }
  }
}

void findPlaces () {
  static char buffer[4096], line[1024];
  int fd = open("/proc/self/maps", O_RDONLY | O_CLOEXEC);
  if (fd < 0) return;
  size_t length = 0;
  ssize_t n;
  while ((n = read(fd, buffer, sizeof(buffer))) > 0) {
    for (ssize_t i = 0; i < n; i++) {
      if (buffer[i] == '\n') {
        line[length] = 0;
        onMapLine(line);
        length = 0;
      } else if (length < sizeof(line) - 1) {
        line[length++] = buffer[i];
      }
    }
  }
  close(fd);
}

void record (int signal, siginfo_t *info, void *context) {
  int fd = open(path, O_WRONLY | O_CREAT | O_TRUNC | O_CLOEXEC, 0600);
  if (fd < 0) return;
  char thread[17] = {0};
  prctl(PR_GET_NAME, thread, 0, 0, 0);
  put("pid: ");
  putNumber((uintptr_t) getpid(), 10);
  put(", thread: ");
  put(thread);
  put(", signal ");
  putNumber((uintptr_t) signal, 10);
  put(" code ");
  if (info->si_code < 0) put("-");
  putNumber((uintptr_t) (info->si_code < 0 ? -info->si_code : info->si_code), 10);
  if (signal != SIGABRT) {
    put(" at 0x");
    putNumber((uintptr_t) info->si_addr, 16);
  }
  put("\n");
  flushLine(fd); // whatever happens next, this much is there

  auto *machine = &((ucontext_t *) context)->uc_mcontext;
#if defined(__aarch64__)
  addFrame((uintptr_t) machine->pc);
  addFrame((uintptr_t) machine->regs[30]);
  // the chain of frames: Android's 64-bit code keeps it
  uintptr_t frame = (uintptr_t) machine->regs[29], low = (uintptr_t) machine->sp;
  const uintptr_t high = low + 1024 * 1024;
  while (frame >= low && frame < high && (frame & 15) == 0 && frameCount < MAX_FRAMES) {
    addFrame(((uintptr_t *) frame)[1] & 0xffffffffffull);
    low = frame + 16;
    frame = ((uintptr_t *) frame)[0];
  }
#elif defined(__arm__)
  addFrame((uintptr_t) machine->arm_pc);
  addFrame((uintptr_t) machine->arm_lr);
#elif defined(__i386__)
  addFrame((uintptr_t) machine->gregs[REG_EIP]);
#elif defined(__x86_64__)
  addFrame((uintptr_t) machine->gregs[REG_RIP]);
#endif
  for (int pass = 0; pass < 2; pass++) {
    // the sure addresses first; the unwinder may itself fall on a broken stack
    if (pass == 1) {
      if (frameCount >= 5) break;
      frameCount = 0;
      memset(names, 0, sizeof(names));
      _Unwind_Backtrace(onFrame, nullptr);
      put("unwound:\n");
    }
    findPlaces();
    for (int i = 0; i < frameCount; i++) {
      put("#");
      putNumber((uintptr_t) i, 10);
      put(" ");
      putNumber(names[i][0] != 0 ? places[i] : frames[i], 16);
      put(" ");
      put(names[i][0] != 0 ? names[i] : "?");
      put("\n");
      flushLine(fd);
    }
  }
  close(fd);
}

void onSignal (int signal, siginfo_t *info, void *context) {
  int index = 0;
  while (index < SIGNAL_COUNT - 1 && SIGNALS[index] != signal) index++;
  if (__sync_bool_compare_and_swap(&written, 0, 1)) {
    alarm(4); // never a frozen app instead of a closed one
    record(signal, info, context);
    alarm(0);
  }
  // then everything as it was without us
  struct sigaction *before = &previous[index];
  sigaction(signal, before, nullptr);
  if ((before->sa_flags & SA_SIGINFO) != 0 && before->sa_sigaction != nullptr) {
    before->sa_sigaction(signal, info, context);
  } else if (info->si_code <= 0) { // sent, not caused by an instruction: it won't come again by itself
    syscall(SYS_tgkill, getpid(), (pid_t) syscall(SYS_gettid), signal);
  }
}

} // namespace

JNI_FUNC(void, tgx101RecordCrashes, jstring file) {
  if (path[0] != 0 || file == nullptr) return;
  const char *chars = env->GetStringUTFChars(file, nullptr);
  if (chars == nullptr) return;
  strncpy(path, chars, sizeof(path) - 1);
  env->ReleaseStringUTFChars(file, chars);
  struct sigaction action;
  memset(&action, 0, sizeof(action));
  sigemptyset(&action.sa_mask);
  action.sa_flags = SA_SIGINFO | SA_ONSTACK;
  action.sa_sigaction = onSignal;
  for (int i = 0; i < SIGNAL_COUNT; i++) sigaction(SIGNALS[i], &action, &previous[i]);
}

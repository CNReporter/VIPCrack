#include <android/log.h>
#include <dlfcn.h>
#include <elf.h>
#include <errno.h>
#include <link.h>
#include <pthread.h>
#include <stdint.h>
#include <string.h>
#include <sys/mman.h>
#include <unistd.h>

#include <atomic>

namespace {

constexpr const char *kTAG = "YunGuaKaCrack";
constexpr const char *kLibApp = "libapp.so";

// Offsets in the installed com.boktime.steamx arm64 libapp.so.
constexpr uintptr_t kRxSetter = 0x65a84c;
constexpr uint32_t kRxSetterFirstWord = 0xa9bf79fdu;  // stp x29,x30,[x15,#-16]!
constexpr uintptr_t kResumeAfterPatch = 0x65a85c;
constexpr uintptr_t kGetStatusWrite = 0x65c864;
constexpr uintptr_t kGetCreditWrite = 0x66c178;
constexpr uintptr_t kResetWrite = 0x660f88;

constexpr uint64_t kFakeCredit = 999999;
constexpr uint64_t kLowAddressMask = 0x0000ffffffffffffULL;

std::atomic<uintptr_t> g_libapp_base{0};
std::atomic<uintptr_t> g_df_rx{0};
std::atomic<uint64_t> g_hits{0};

}  // namespace

extern "C" __attribute__((visibility("hidden"))) uintptr_t g_rx_return;
extern "C" __attribute__((visibility("hidden"))) void rx_relay();
extern "C" __attribute__((visibility("hidden"))) void rx_before(uint64_t *frame);

/*
 * rx_relay saved the following frame before calling us:
 *   frame[0] = x29, frame[1] = x30, frame[2] = x1, frame[3] = x2,
 *   frame[4] = x3, frame[5] = x4, frame[6] = x15.
 * x1 is the RxObject receiver and x2 the new tagged Dart value.
 */
extern "C" __attribute__((visibility("hidden"))) void rx_before(uint64_t *frame) {
    const uintptr_t base = g_libapp_base.load(std::memory_order_relaxed);
    if (base == 0) {
        return;
    }

    const uint64_t receiver = frame[2];
    const uint64_t lr = frame[1] & kLowAddressMask;
    const uintptr_t old_df = g_df_rx.load(std::memory_order_relaxed);

    // Learn the identity of AppState.field_df from the three methods that
    // assign the user's backed credit/status snapshot. This avoids scanning
    // Dart's heap and survives GC moving other objects.
    if (lr == (base + kGetStatusWrite) ||
        lr == (base + kGetCreditWrite) ||
        lr == (base + kResetWrite)) {
        if (old_df != receiver) {
            g_df_rx.store(receiver, std::memory_order_relaxed);
            __android_log_print(ANDROID_LOG_INFO, kTAG,
                                "learned AppState.field_df RxInt at %p (caller +0x%lx)",
                                reinterpret_cast<void *>(receiver),
                                static_cast<unsigned long>(lr - base));
        }
    }

    if (receiver == g_df_rx.load(std::memory_order_relaxed)) {
        // Dart stores small integers as tagged Smi: raw = value << 1.
        frame[3] = kFakeCredit << 1;
        const uint64_t hit = g_hits.fetch_add(1, std::memory_order_relaxed) + 1;
        if (hit <= 4) {
            __android_log_print(ANDROID_LOG_INFO, kTAG,
                                "RxInt credit write intercepted (#%llu) -> %llu",
                                static_cast<unsigned long long>(hit),
                                static_cast<unsigned long long>(kFakeCredit));
        }
    }
}

namespace {

uintptr_t FindLibApp() {
    struct FindContext {
        uintptr_t base;
    } context{0};

    dl_iterate_phdr(
        [](dl_phdr_info *info, size_t, void *opaque) -> int {
            auto *ctx = static_cast<FindContext *>(opaque);
            if (info->dlpi_name != nullptr &&
                strstr(info->dlpi_name, kLibApp) != nullptr) {
                ctx->base = static_cast<uintptr_t>(info->dlpi_addr);
                return 1;
            }
            return 0;
        },
        &context);
    return context.base;
}

bool InstallHook(uintptr_t base) {
    auto *target = reinterpret_cast<uint32_t *>(base + kRxSetter);
    const uintptr_t relay = reinterpret_cast<uintptr_t>(&rx_relay);
    if (relay == 0) {
        return false;
    }

    struct __attribute__((packed)) Patch {
        uint32_t ldr_x16_pc8;
        uint32_t br_x16;
        uint64_t relay;
    };
    static_assert(sizeof(Patch) == 16, "arm64 patch must be 16 bytes");

    Patch patch;
    patch.ldr_x16_pc8 = 0x58000050u;  // ldr x16, #8
    patch.br_x16 = 0xd61f0200u;       // br x16
    patch.relay = relay;

    g_libapp_base.store(base, std::memory_order_release);
    g_rx_return = base + kResumeAfterPatch;

    const long page_size = sysconf(_SC_PAGESIZE);
    if (page_size <= 0) {
        return false;
    }
    const uintptr_t page = reinterpret_cast<uintptr_t>(target) &
                           ~static_cast<uintptr_t>(page_size - 1);
    const size_t page_mask = static_cast<size_t>(page_size - 1);
    const size_t span = ((reinterpret_cast<uintptr_t>(target) + sizeof(Patch) - page) +
                         page_mask) &
                        ~page_mask;

    errno = 0;
    // Change the single text page straight to RWX. On Android, removing X
    // and then trying to add it back to a file-backed executable mapping is
    // rejected by the SELinux execmem policy, so keep it executable
    // throughout the very short patch window (the same approach used by
    // native inline-hook runtimes).
    if (mprotect(reinterpret_cast<void *>(page), span,
                 PROT_READ | PROT_WRITE | PROT_EXEC) != 0) {
        __android_log_print(ANDROID_LOG_ERROR, kTAG,
                            "mprotect(RWX) failed at %p: errno=%d (%s)",
                            reinterpret_cast<void *>(target), errno, strerror(errno));
        return false;
    }

    memcpy(target, &patch, sizeof(patch));
    __builtin___clear_cache(reinterpret_cast<char *>(target),
                            reinterpret_cast<char *>(target) + sizeof(patch));

    __android_log_print(ANDROID_LOG_INFO, kTAG,
                        "hook installed: libapp=%p target=%p relay=%p",
                        reinterpret_cast<void *>(base),
                        reinterpret_cast<void *>(target),
                        reinterpret_cast<void *>(relay));
    return true;
}

void *Worker(void *) {
    __android_log_print(ANDROID_LOG_INFO, kTAG, "native worker started");
    bool reported_layout = false;
    for (;;) {
        const uintptr_t base = FindLibApp();
        if (base != 0) {
            const auto *target = reinterpret_cast<const uint32_t *>(base + kRxSetter);
            const uint32_t first_word = *target;
            if (first_word == kRxSetterFirstWord) {
                if (InstallHook(base)) {
                    return nullptr;
                }
                __android_log_print(ANDROID_LOG_ERROR, kTAG,
                                    "hook installation failed; retrying");
            } else if (!reported_layout) {
                reported_layout = true;
                __android_log_print(ANDROID_LOG_WARN, kTAG,
                                    "libapp=%p unexpected Rx setter word 0x%08x at +0x%lx",
                                    reinterpret_cast<void *>(base), first_word,
                                    static_cast<unsigned long>(kRxSetter));
            }
        }
        usleep(2000);
    }
}

__attribute__((constructor)) void OnLoad() {
    static std::atomic<bool> started{false};
    if (started.exchange(true)) {
        return;
    }
    pthread_t thread;
    if (pthread_create(&thread, nullptr, Worker, nullptr) == 0) {
        pthread_detach(thread);
    } else {
        __android_log_print(ANDROID_LOG_ERROR, kTAG, "pthread_create failed");
    }
}

}  // namespace

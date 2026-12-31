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
#include <cstdio>

namespace {

constexpr const char *kTAG = "YunGuaKaCrack";
constexpr const char *kLibApp = "libapp.so";

// Offsets in the installed com.boktime.steamx arm64 libapp.so.
constexpr uintptr_t kRxSetter = 0x65a84c;
constexpr uint32_t kRxSetterFirstWord = 0xa9bf79fdu;  // stp x29,x30,[x15,#-16]!
constexpr uintptr_t kResumeAfterPatch = 0x65a85c;

// Return addresses (the instruction after each Rx value= call) for the
// AppState credit/status snapshot. AppState exposes four reactive fields:
//   field_db: remaining active days shown on the home activation card
//   field_df: credits shown by the activate page
//   field_e3: user_status_code; UI renders the badge green when non-zero
//   field_eb: user_status(_text); the badge label
constexpr uintptr_t kGetStatusActiveDaysWrite = 0x65cd34;
constexpr uintptr_t kGetStatusCreditWrite = 0x65c864;
constexpr uintptr_t kGetStatusColorWrite = 0x65c8fc;
constexpr uintptr_t kGetStatusLabelWrite = 0x65ca3c;
constexpr uintptr_t kGetCreditCreditWrite = 0x66c178;
constexpr uintptr_t kGetCreditLabelWrite = 0x66c220;
constexpr uintptr_t kGetCreditColorWrite = 0x66c2c4;
constexpr uintptr_t kResetActiveDaysWrite = 0x660f74;
constexpr uintptr_t kResetCreditWrite = 0x660f88;
constexpr uintptr_t kResetColorWrite = 0x660f9c;
constexpr uintptr_t kResetLabelWrite = 0x660fd8;

constexpr uint64_t kFakeCredit = 999999;
constexpr uint64_t kFakeStatusColor = 1;
constexpr uint64_t kFakeActiveDays = 36500;
constexpr uint64_t kLowAddressMask = 0x0000ffffffffffffULL;

// The Dart String class id differs between engine versions, so it is learned
// at runtime from the app's own label string. Label rewriting stays disabled
// until a valid sample has been seen; see InspectString().
std::atomic<uint32_t> g_string_cid{0};
std::atomic<uint32_t> g_string_wide{0};

std::atomic<uintptr_t> g_libapp_base{0};
std::atomic<uintptr_t> g_db_rx{0};
std::atomic<uintptr_t> g_df_rx{0};
std::atomic<uintptr_t> g_e3_rx{0};
std::atomic<uintptr_t> g_eb_rx{0};
std::atomic<uint64_t> g_loading_label{0};
std::atomic<uint64_t> g_days_hits{0};
std::atomic<uint64_t> g_credit_hits{0};
std::atomic<uint64_t> g_color_hits{0};
std::atomic<uint64_t> g_label_hits{0};
std::atomic<uint64_t> g_label_misses{0};

uint32_t ReadU32(uintptr_t address) {
    uint32_t value;
    memcpy(&value, reinterpret_cast<const void *>(address), sizeof(value));
    return value;
}

void WriteU32(uintptr_t address, uint32_t value) {
    memcpy(reinterpret_cast<void *>(address), &value, sizeof(value));
}

void WriteU16(uintptr_t address, uint16_t value) {
    memcpy(reinterpret_cast<void *>(address), &value, sizeof(value));
}

uint16_t ReadU16(uintptr_t address) {
    uint16_t value;
    memcpy(&value, reinterpret_cast<const void *>(address), sizeof(value));
    return value;
}

bool IsWideTextUnit(uint16_t unit) {
    // Printable ASCII, CJK ideographs and common CJK/full-width punctuation.
    return (unit >= 0x20 && unit <= 0x7e) ||
           (unit >= 0x2010 && unit <= 0x2027) ||
           (unit >= 0x3000 && unit <= 0x303f) ||
           (unit >= 0x4e00 && unit <= 0x9fff) ||
           (unit >= 0xff00 && unit <= 0xffef);
}

/*
 * Validates that a tagged value looks like a Dart String using the compressed
 * pointer layout of this engine: header (tags + hash) at +0, Smi length at +8,
 * character data at +16. Length is bounded to 64 units and the content must be
 * readable text. Anything unexpected is rejected so the hook never writes into
 * an object whose layout it does not understand (a bad class id here corrupts
 * the Dart heap and crashes the app).
 */
bool InspectString(uint64_t tagged, uint32_t *cid_out, uint32_t *len_out, bool *wide_out) {
    if (tagged == 0 || (tagged & 1ULL) == 0) {
        return false;
    }
    const uintptr_t object = static_cast<uintptr_t>(tagged - 1);
    const uint32_t cid = (ReadU32(object) >> 12) & 0xfffffu;
    if (cid == 0) {
        return false;
    }
    const uint32_t len = ReadU32(object + 8) >> 1;
    if (len == 0 || len > 64) {
        return false;
    }
    bool wide_text = false;
    bool all_wide_units = true;
    for (uint32_t i = 0; i < len; ++i) {
        const uint16_t unit = ReadU16(object + 16 + i * 2);
        if (unit > 0x7e) {
            wide_text = true;
        }
        if (!IsWideTextUnit(unit)) {
            all_wide_units = false;
            break;
        }
    }
    if (!all_wide_units || !wide_text) {
        // One-byte (Latin-1) strings are not rewritten; only wide text is.
        return false;
    }
    *cid_out = cid;
    *len_out = len;
    *wide_out = true;
    return true;
}

void LearnStringClass(uint64_t tagged) {
    uint32_t cid = 0;
    uint32_t len = 0;
    bool wide = false;
    if (!InspectString(tagged, &cid, &len, &wide) || !wide) {
        return;
    }
    const uint32_t previous = g_string_cid.exchange(cid, std::memory_order_acq_rel);
    g_string_wide.store(1, std::memory_order_relaxed);
    if (previous != cid) {
        __android_log_print(ANDROID_LOG_INFO, kTAG,
                            "learned Dart String cid=%u (sample len=%u)",
                            cid, len);
    }
}

/*
 * Replace a response-provided status String in place with "已激活". The UI
 * only uses the pair (field_e3 != 0, field_eb), so keeping the badge short
 * lets us reuse Dart's normal two-byte String object and tagged pointer
 * without fabricating GC-visible objects. Only strings whose class id matches
 * the learned sample and whose content is readable wide text are touched.
 */
bool RewriteActiveLabel(uint64_t tagged, uint64_t loading_label) {
    if (tagged == 0 || tagged == loading_label) {
        return false;
    }
    const uint32_t known_cid = g_string_cid.load(std::memory_order_acquire);
    if (known_cid == 0) {
        return false;
    }
    uint32_t cid = 0;
    uint32_t old_length = 0;
    bool wide = false;
    if (!InspectString(tagged, &cid, &old_length, &wide) || !wide) {
        return false;
    }
    if (cid != known_cid || old_length < 3) {
        return false;
    }
    const uintptr_t object = static_cast<uintptr_t>(tagged - 1);
    constexpr uint16_t kActiveLabel[] = {0x5df2, 0x6fc0, 0x6d3b};
    for (uint32_t i = 0; i < 3; ++i) {
        WriteU16(object + 16 + i * 2, kActiveLabel[i]);
    }
    for (uint32_t i = 3; i < old_length; ++i) {
        WriteU16(object + 16 + i * 2, 0);
    }
    WriteU32(object + 8, 3u << 1);
    return true;
}

void LearnReceiver(std::atomic<uintptr_t> &slot, uintptr_t receiver,
                   const char *field, uintptr_t base, uintptr_t lr) {
    const uintptr_t previous = slot.exchange(receiver, std::memory_order_acq_rel);
    if (previous != receiver) {
        __android_log_print(ANDROID_LOG_INFO, kTAG,
                            "learned AppState.%s Rx at %p (caller +0x%lx)",
                            field, reinterpret_cast<void *>(receiver),
                            static_cast<unsigned long>(lr - base));
    }
}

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

    const uintptr_t receiver = static_cast<uintptr_t>(frame[2]);
    const uintptr_t lr = frame[1] & kLowAddressMask;

    // Learn all four reactive receivers from the known response/reset write
    // sites instead of scanning Dart's heap.
    if (lr == base + kGetStatusActiveDaysWrite ||
        lr == base + kResetActiveDaysWrite) {
        LearnReceiver(g_db_rx, receiver, "field_db", base, lr);
    } else if (lr == base + kGetStatusCreditWrite ||
        lr == base + kGetCreditCreditWrite ||
        lr == base + kResetCreditWrite) {
        LearnReceiver(g_df_rx, receiver, "field_df", base, lr);
    } else if (lr == base + kGetStatusColorWrite ||
               lr == base + kGetCreditColorWrite ||
               lr == base + kResetColorWrite) {
        LearnReceiver(g_e3_rx, receiver, "field_e3", base, lr);
    } else if (lr == base + kGetStatusLabelWrite ||
               lr == base + kGetCreditLabelWrite ||
               lr == base + kResetLabelWrite) {
        LearnReceiver(g_eb_rx, receiver, "field_eb", base, lr);
        if (lr == base + kResetLabelWrite) {
            g_loading_label.store(frame[3], std::memory_order_relaxed);
            LearnStringClass(frame[3]);
        }
    }

    if (receiver == g_df_rx.load(std::memory_order_acquire)) {
        // Dart stores small integers as tagged Smi: raw = value << 1.
        frame[3] = kFakeCredit << 1;
        const uint64_t hit =
            g_credit_hits.fetch_add(1, std::memory_order_relaxed) + 1;
        if (hit <= 4) {
            __android_log_print(ANDROID_LOG_INFO, kTAG,
                                "RxInt credit write intercepted (#%llu) -> %llu",
                                static_cast<unsigned long long>(hit),
                                static_cast<unsigned long long>(kFakeCredit));
        }
    } else if (receiver == g_e3_rx.load(std::memory_order_acquire)) {
        frame[3] = kFakeStatusColor << 1;
        const uint64_t hit =
            g_color_hits.fetch_add(1, std::memory_order_relaxed) + 1;
        if (hit <= 4) {
            __android_log_print(ANDROID_LOG_INFO, kTAG,
                                "RxInt activation status write intercepted "
                                "(#%llu) -> %llu",
                                static_cast<unsigned long long>(hit),
                                static_cast<unsigned long long>(kFakeStatusColor));
        }
    } else if (receiver == g_db_rx.load(std::memory_order_acquire)) {
        // RxInt field_db controls the home card's activated/free branch.
        frame[3] = kFakeActiveDays << 1;
        const uint64_t hit =
            g_days_hits.fetch_add(1, std::memory_order_relaxed) + 1;
        if (hit <= 4) {
            __android_log_print(ANDROID_LOG_INFO, kTAG,
                                "RxInt active-days write intercepted (#%llu) -> %llu",
                                static_cast<unsigned long long>(hit),
                                static_cast<unsigned long long>(kFakeActiveDays));
        }
    } else if (receiver == g_eb_rx.load(std::memory_order_acquire)) {
        const uint64_t loading = g_loading_label.load(std::memory_order_relaxed);
        if (g_string_cid.load(std::memory_order_acquire) == 0) {
            LearnStringClass(frame[3]);
        }
        if (RewriteActiveLabel(frame[3], loading)) {
            const uint64_t hit =
                g_label_hits.fetch_add(1, std::memory_order_relaxed) + 1;
            if (hit <= 4) {
                __android_log_print(ANDROID_LOG_INFO, kTAG,
                                    "RxString activation label intercepted (#%llu)",
                                    static_cast<unsigned long long>(hit));
            }
        } else if (frame[3] != loading) {
            const uint64_t miss =
                g_label_misses.fetch_add(1, std::memory_order_relaxed) + 1;
            if (miss <= 2) {
                __android_log_print(ANDROID_LOG_WARN, kTAG,
                                    "RxString activation label not rewritten "
                                    "(value=0x%llx)",
                                    static_cast<unsigned long long>(frame[3]));
            }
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

// Reads the GNU build ID from the ELF notes of the mapped libapp.so and logs
// it once. The ID identifies the exact target build the offsets belong to.
void LogBuildId(uintptr_t base) {
    const auto *ehdr = reinterpret_cast<const Elf64_Ehdr *>(base);
    if (ehdr->e_ident[EI_MAG0] != ELFMAG0 || ehdr->e_ident[EI_MAG1] != ELFMAG1 ||
        ehdr->e_ident[EI_MAG2] != ELFMAG2 || ehdr->e_ident[EI_MAG3] != ELFMAG3 ||
        ehdr->e_ident[EI_CLASS] != ELFCLASS64) {
        __android_log_print(ANDROID_LOG_WARN, kTAG, "libapp is not an ELF64 image");
        return;
    }
    const auto *phdrs = reinterpret_cast<const Elf64_Phdr *>(base + ehdr->e_phoff);
    for (uint16_t i = 0; i < ehdr->e_phnum; ++i) {
        const Elf64_Phdr &phdr = phdrs[i];
        if (phdr.p_type != PT_NOTE) {
            continue;
        }
        const auto *note = reinterpret_cast<const uint8_t *>(base + phdr.p_vaddr);
        uintptr_t offset = 0;
        while (offset + sizeof(Elf64_Nhdr) <= phdr.p_memsz) {
            const auto *nhdr = reinterpret_cast<const Elf64_Nhdr *>(note + offset);
            const uintptr_t name_size = (nhdr->n_namesz + 3u) & ~static_cast<uintptr_t>(3u);
            const uintptr_t desc_size = (nhdr->n_descsz + 3u) & ~static_cast<uintptr_t>(3u);
            const uintptr_t desc_offset = offset + sizeof(Elf64_Nhdr) + name_size;
            if (desc_offset + desc_size > phdr.p_memsz) {
                break;
            }
            const char *name = reinterpret_cast<const char *>(note + offset + sizeof(Elf64_Nhdr));
            if (nhdr->n_type == NT_GNU_BUILD_ID && nhdr->n_namesz == 3 &&
                name[0] == 'G' && name[1] == 'N' && name[2] == 'U') {
                const size_t bytes = nhdr->n_descsz > 32 ? 32 : nhdr->n_descsz;
                char hex[2 * 32 + 1];
                for (size_t b = 0; b < bytes; ++b) {
                    std::snprintf(hex + b * 2, 3, "%02x", note[desc_offset + b]);
                }
                hex[bytes * 2] = '\0';
                __android_log_print(ANDROID_LOG_INFO, kTAG,
                                    "libapp build-id=%s base=%p", hex,
                                    reinterpret_cast<void *>(base));
                return;
            }
            offset = desc_offset + desc_size;
        }
    }
    __android_log_print(ANDROID_LOG_INFO, kTAG, "libapp build-id not found");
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
    bool reported_build = false;
    for (;;) {
        const uintptr_t base = FindLibApp();
        if (base != 0) {
            if (!reported_build) {
                reported_build = true;
                LogBuildId(base);
            }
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

#include <jni.h>
#include <android/native_window_jni.h>
#include <pthread.h>
#include <dlfcn.h>
#include <sys/stat.h>
#include <cstring>
#include <string>
#include <mutex>

namespace {
using HostMain = int (*)(int, char **);
using SetWindow = void (*)(ANativeWindow *);
using Lifecycle = void (*)(int);

std::mutex hostMutex;
void *hostHandle = nullptr;             // Kept loaded for the process lifetime.
HostMain hostMain = nullptr;
SetWindow hostSetWindow = nullptr;
Lifecycle hostLifecycle = nullptr;
pthread_t hostThread{};
bool hostStarted = false;
bool hostFinished = false;
int hostExitCode = 0;
std::string packDirectory;

struct UtfChars {
    JNIEnv *env;
    jstring value;
    const char *chars;
    UtfChars(JNIEnv *e, jstring v) : env(e), value(v), chars(v ? e->GetStringUTFChars(v, nullptr) : nullptr) {}
    ~UtfChars() { if (chars) env->ReleaseStringUTFChars(value, chars); }
};

void *runHost(void *) {
    // nxhost_main is synchronous; its argv storage remains valid for the whole call.
    char arg0[] = "nubecita";
    char *argv[] = {arg0, const_cast<char *>(packDirectory.c_str()), nullptr};
    const int result = hostMain(2, argv);
    std::lock_guard<std::mutex> lock(hostMutex);
    hostExitCode = result;
    hostFinished = true;
    return nullptr;
}

jstring result(JNIEnv *env, const char *s) { return env->NewStringUTF(s); }
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermarioparty_MainActivity_nativeHostStart(
        JNIEnv *env, jobject, jstring libraryValue, jstring packValue, jobject surfaceValue) {
    UtfChars library(env, libraryValue), pack(env, packValue);
    if (!library.chars || !pack.chars) return result(env, "Missing host library path or prepared pack directory.");
    struct stat st{};
    if (stat(library.chars, &st) != 0 || !S_ISREG(st.st_mode))
        return result(env, "Host library file does not exist.");
    if (stat(pack.chars, &st) != 0 || !S_ISDIR(st.st_mode))
        return result(env, "Prepared pack directory does not exist.");

    std::lock_guard<std::mutex> lock(hostMutex);
    if (hostStarted) return result(env, hostFinished ? "Host already exited; restart requires a fresh app process." : "Native host is already running.");
    hostHandle = dlopen(library.chars, RTLD_NOW | RTLD_LOCAL);
    if (!hostHandle) {
        const char *e = dlerror();
        return result(env, e ? e : "Could not load ARM64 host library.");
    }
    hostMain = reinterpret_cast<HostMain>(dlsym(hostHandle, "nxhost_main"));
    hostSetWindow = reinterpret_cast<SetWindow>(dlsym(hostHandle, "nxhost_set_window"));
    hostLifecycle = reinterpret_cast<Lifecycle>(dlsym(hostHandle, "nxhost_lifecycle"));
    if (!hostMain || !hostSetWindow || !hostLifecycle) {
        dlclose(hostHandle); hostHandle = nullptr;
        hostMain = nullptr; hostSetWindow = nullptr; hostLifecycle = nullptr;
        return result(env, "Host is missing nxhost_main, nxhost_set_window, or nxhost_lifecycle.");
    }

    packDirectory.assign(pack.chars);
    ANativeWindow *window = surfaceValue ? ANativeWindow_fromSurface(env, surfaceValue) : nullptr;
    if (surfaceValue && !window) return result(env, "Could not acquire Android render surface.");
    hostSetWindow(window); // Upstream API acquires its own window reference.
    if (window) ANativeWindow_release(window);

    pthread_attr_t attr;
    pthread_attr_init(&attr);
    pthread_attr_setstacksize(&attr, 8u * 1024u * 1024u);
    const int createResult = pthread_create(&hostThread, &attr, runHost, nullptr);
    pthread_attr_destroy(&attr);
    if (createResult != 0) {
        hostSetWindow(nullptr);
        return result(env, "Could not create the native host thread.");
    }
    hostStarted = true;
    return result(env, "Native host thread started with the prepared pack directory.");
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermarioparty_MainActivity_nativeHostSetWindow(
        JNIEnv *env, jobject, jobject surfaceValue) {
    std::lock_guard<std::mutex> lock(hostMutex);
    if (!hostSetWindow) return result(env, "Native host is not loaded.");
    ANativeWindow *window = surfaceValue ? ANativeWindow_fromSurface(env, surfaceValue) : nullptr;
    if (surfaceValue && !window) return result(env, "Could not acquire Android render surface.");
    hostSetWindow(window);
    if (window) ANativeWindow_release(window);
    return result(env, surfaceValue ? "Render surface forwarded to native host." : "Render surface detached.");
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermarioparty_MainActivity_nativeHostLifecycle(
        JNIEnv *env, jobject, jint event) {
    if (event < 0 || event > 5) return result(env, "Invalid lifecycle event.");
    std::lock_guard<std::mutex> lock(hostMutex);
    if (!hostLifecycle) return result(env, "Native host is not loaded.");
    hostLifecycle(event);
    return result(env, "Lifecycle event forwarded.");
}

#include <jni.h>

extern "C"
JNIEXPORT jstring JNICALL
Java_com_lixmodz_supermarioparty_MainActivity_nativeStatus(
        JNIEnv* env,
        jobject /* this */) {
    return env->NewStringUTF(
        "ARM64 JNI bridge loaded. Game runtime is not implemented."
    );
}

#include <jni.h>
#include "nximport.h"

JNIEXPORT jint JNICALL
Java_dev_peanuts_importer_Native_verifyNup(JNIEnv *env, jclass cls, jstring path) {
    (void)cls;
    if (!path) return -1;
    const char *file = (*env)->GetStringUTFChars(env, path, 0);
    if (!file) return -1;
    const int result = nximport_verify_nup(file, 0, 0);
    (*env)->ReleaseStringUTFChars(env, path, file);
    return result;
}

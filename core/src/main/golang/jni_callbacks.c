#ifdef __ANDROID__

#include <jni.h>
#include <pthread.h>
#include <stdlib.h>
#include <string.h>
#include "jni_bridge.h"

static JavaVM *g_jvm = NULL;
static pthread_mutex_t g_cb_mutex = PTHREAD_MUTEX_INITIALIZER;
static jobject g_cb_obj = NULL;
static jmethodID g_protect_fd_mid = NULL;
static jmethodID g_resolve_pkg_mid = NULL;
static jmethodID g_on_log_mid = NULL;

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved) {
    (void)reserved;
    g_jvm = vm;
    return JNI_VERSION_1_6;
}

void epeius_set_platform_callback(JNIEnv *env, jobject callback) {
    pthread_mutex_lock(&g_cb_mutex);
    if (g_cb_obj != NULL) {
        (*env)->DeleteGlobalRef(env, g_cb_obj);
        g_cb_obj = NULL;
    }
    if (callback != NULL) {
        g_cb_obj = (*env)->NewGlobalRef(env, callback);
        jclass cls = (*env)->GetObjectClass(env, callback);
        g_protect_fd_mid = (*env)->GetMethodID(env, cls, "protectFd", "(I)Z");
        g_resolve_pkg_mid = (*env)->GetMethodID(env, cls, "resolvePackageName", "(ILjava/lang/String;ILjava/lang/String;I)Ljava/lang/String;");
        g_on_log_mid = (*env)->GetMethodID(env, cls, "onLog", "(Ljava/lang/String;Ljava/lang/String;)V");
        (*env)->DeleteLocalRef(env, cls);
    }
    pthread_mutex_unlock(&g_cb_mutex);
}

static int attach_env(JNIEnv **out_env, int *did_attach) {
    *did_attach = 0;
    if (g_jvm == NULL) return 0;
    jint status = (*g_jvm)->GetEnv(g_jvm, (void **)out_env, JNI_VERSION_1_6);
    if (status == JNI_EDETACHED) {
        if ((*g_jvm)->AttachCurrentThread(g_jvm, out_env, NULL) != JNI_OK) {
            return 0;
        }
        *did_attach = 1;
    } else if (status != JNI_OK) {
        return 0;
    }
    return 1;
}

static void detach_env(int did_attach) {
    if (did_attach && g_jvm != NULL) {
        (*g_jvm)->DetachCurrentThread(g_jvm);
    }
}

int epeius_protect_fd(int fd) {
    JNIEnv *env = NULL;
    int did_attach = 0;
    int result = 1;

    pthread_mutex_lock(&g_cb_mutex);
    jobject cb = g_cb_obj;
    jmethodID mid = g_protect_fd_mid;
    if (cb == NULL || mid == NULL) {
        pthread_mutex_unlock(&g_cb_mutex);
        return 1;
    }
    if (attach_env(&env, &did_attach)) {
        if ((*env)->PushLocalFrame(env, 8) == 0) {
            jboolean ok = (*env)->CallBooleanMethod(env, cb, mid, (jint)fd);
            if ((*env)->ExceptionCheck(env)) {
                (*env)->ExceptionClear(env);
                result = 0;
            } else {
                result = ok ? 1 : 0;
            }
            (*env)->PopLocalFrame(env, NULL);
        }
        detach_env(did_attach);
    }
    pthread_mutex_unlock(&g_cb_mutex);
    return result;
}

char *epeius_resolve_package_name(int protocol, const char *src_ip, int src_port, const char *dst_ip, int dst_port) {
    JNIEnv *env = NULL;
    int did_attach = 0;
    char *ret = NULL;

    pthread_mutex_lock(&g_cb_mutex);
    jobject cb = g_cb_obj;
    jmethodID mid = g_resolve_pkg_mid;
    if (cb == NULL || mid == NULL) {
        pthread_mutex_unlock(&g_cb_mutex);
        return NULL;
    }
    if (attach_env(&env, &did_attach)) {
        if ((*env)->PushLocalFrame(env, 16) == 0) {
            jstring jsrc = (*env)->NewStringUTF(env, src_ip ? src_ip : "");
            jstring jdst = (*env)->NewStringUTF(env, dst_ip ? dst_ip : "");
            jstring jpkg = (jstring)(*env)->CallObjectMethod(
                env, cb, mid, (jint)protocol, jsrc, (jint)src_port, jdst, (jint)dst_port
            );
            if ((*env)->ExceptionCheck(env)) {
                (*env)->ExceptionClear(env);
            } else if (jpkg != NULL) {
                const char *utf = (*env)->GetStringUTFChars(env, jpkg, NULL);
                if (utf != NULL) {
                    ret = strdup(utf);
                    (*env)->ReleaseStringUTFChars(env, jpkg, utf);
                }
            }
            (*env)->PopLocalFrame(env, NULL);
        }
        detach_env(did_attach);
    }
    pthread_mutex_unlock(&g_cb_mutex);
    return ret;
}

void epeius_on_log(const char *level, const char *payload) {
    JNIEnv *env = NULL;
    int did_attach = 0;

    pthread_mutex_lock(&g_cb_mutex);
    jobject cb = g_cb_obj;
    jmethodID mid = g_on_log_mid;
    if (cb == NULL || mid == NULL) {
        pthread_mutex_unlock(&g_cb_mutex);
        return;
    }
    if (attach_env(&env, &did_attach)) {
        if ((*env)->PushLocalFrame(env, 16) == 0) {
            jstring jlvl = (*env)->NewStringUTF(env, level ? level : "");
            jstring jpld = (*env)->NewStringUTF(env, payload ? payload : "");
            (*env)->CallVoidMethod(env, cb, mid, jlvl, jpld);
            if ((*env)->ExceptionCheck(env)) {
                (*env)->ExceptionClear(env);
            }
            (*env)->PopLocalFrame(env, NULL);
        }
        detach_env(did_attach);
    }
    pthread_mutex_unlock(&g_cb_mutex);
}

#endif

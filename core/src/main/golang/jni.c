#ifdef __ANDROID__

#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include "jni_bridge.h"

extern void epeius_set_platform_callback(JNIEnv *env, jobject callback);

extern void goInit(char *homeDir, char *configPath);
extern void goUpdateSystemDns(char *serversCsv);
extern char *goCoreVersion(void);
extern char *goStart(int tunFd);
extern char *goReload(int tunFd);
extern void goStop(void);
extern char *goGetTunnelSnapshotJson(void);
extern char *goGetProxyGroupsJson(void);
extern int goSelectProxy(char *groupName, char *nodeName);
extern char *goTestGroupDelayJson(char *groupName);
extern int goTestNodeDelay(char *nodeName);
extern char *goGetProxyProvidersJson(void);
extern char *goUpdateProxyProvider(char *name);
extern char *goTestProxyProviderDelayJson(char *name);
extern char *goGetRulesJson(void);
extern char *goGetRuleProvidersJson(void);
extern char *goUpdateRuleProvider(char *name);
extern char *goGetConnectionsJson(void);
extern void goCloseConnection(char *id);
extern void goCloseAllConnections(void);
extern char *goGetLogsJson(void);
extern char *goGetLogsSinceJson(long long afterId, long long epoch);
extern void goClearLogs(void);
extern int goSetMode(char *mode);
extern char *goReadConfigModelJson(void);
extern char *goReadTunBootConfigJson(void);
extern char *goPatchSettingsJson(char *settingsJson);
extern char *goUpsertProxyJson(char *oldName, char *proxyJson);
extern char *goDeleteProxy(char *name);
extern char *goUpsertProxyProviderJson(char *oldName, char *providerJson);
extern char *goDeleteProxyProvider(char *name);
extern char *goUpsertProxyGroupJson(char *oldName, char *groupJson);
extern char *goDeleteProxyGroup(char *name);
extern char *goSaveRulesJson(char *rulesJson);
extern char *goUpsertRuleProviderJson(char *oldName, char *providerJson);
extern char *goDeleteRuleProvider(char *name);
extern char *goReorderEntities(char *kind, char *namesJson);
extern char *goImportRawConfig(char *rawYaml);
extern char *goValidateConfig(char *rawYaml);

static jstring wrap_and_free(JNIEnv *env, char *str) {
    if (str == NULL) return (*env)->NewStringUTF(env, "");
    jstring jstr = (*env)->NewStringUTF(env, str);
    free(str);
    return jstr;
}

static char *dup_jstring(JNIEnv *env, jstring jstr) {
    if (jstr == NULL) return strdup("");
    const char *utf = (*env)->GetStringUTFChars(env, jstr, NULL);
    char *copy = utf ? strdup(utf) : strdup("");
    if (utf) (*env)->ReleaseStringUTFChars(env, jstr, utf);
    return copy;
}

static jstring call_go_str0(JNIEnv *env, char *(*fn)(void)) {
    return wrap_and_free(env, fn());
}

static jstring call_go_str1(JNIEnv *env, jstring a1, char *(*fn)(char *)) {
    char *c1 = dup_jstring(env, a1);
    char *res = fn(c1);
    free(c1);
    return wrap_and_free(env, res);
}

static jstring call_go_str2(JNIEnv *env, jstring a1, jstring a2, char *(*fn)(char *, char *)) {
    char *c1 = dup_jstring(env, a1);
    char *c2 = dup_jstring(env, a2);
    char *res = fn(c1, c2);
    free(c1);
    free(c2);
    return wrap_and_free(env, res);
}

static jboolean call_go_bool1(JNIEnv *env, jstring a1, int (*fn)(char *)) {
    char *c1 = dup_jstring(env, a1);
    int ok = fn(c1);
    free(c1);
    return ok ? JNI_TRUE : JNI_FALSE;
}

static jboolean call_go_bool2(JNIEnv *env, jstring a1, jstring a2, int (*fn)(char *, char *)) {
    char *c1 = dup_jstring(env, a1);
    char *c2 = dup_jstring(env, a2);
    int ok = fn(c1, c2);
    free(c1);
    free(c2);
    return ok ? JNI_TRUE : JNI_FALSE;
}

static void call_go_void1(JNIEnv *env, jstring a1, void (*fn)(char *)) {
    char *c1 = dup_jstring(env, a1);
    fn(c1);
    free(c1);
}

#define BRIDGE(name) Java_com_epeius_core_MihomoBridge_##name

JNIEXPORT void JNICALL BRIDGE(nativeInit)(JNIEnv *env, jobject thiz, jstring homeDir, jstring configPath, jobject callback) {
    (void)thiz;
    epeius_set_platform_callback(env, callback);
    char *home = dup_jstring(env, homeDir);
    char *cfg = dup_jstring(env, configPath);
    goInit(home, cfg);
    free(home);
    free(cfg);
}

JNIEXPORT void JNICALL BRIDGE(nativeUpdateSystemDns)(JNIEnv *env, jobject thiz, jstring serversCsv) {
    (void)thiz;
    call_go_void1(env, serversCsv, goUpdateSystemDns);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeGetVersion)(JNIEnv *env, jobject thiz) {
    (void)thiz;
    return call_go_str0(env, goCoreVersion);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeStart)(JNIEnv *env, jobject thiz, jint tunFd) {
    (void)thiz;
    return wrap_and_free(env, goStart((int)tunFd));
}

JNIEXPORT jstring JNICALL BRIDGE(nativeReload)(JNIEnv *env, jobject thiz, jint tunFd) {
    (void)thiz;
    return wrap_and_free(env, goReload((int)tunFd));
}

JNIEXPORT void JNICALL BRIDGE(nativeStop)(JNIEnv *env, jobject thiz) {
    (void)env;
    (void)thiz;
    goStop();
}

JNIEXPORT jstring JNICALL BRIDGE(nativeGetTunnelSnapshotJson)(JNIEnv *env, jobject thiz) {
    (void)thiz;
    return call_go_str0(env, goGetTunnelSnapshotJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeGetProxyGroupsJson)(JNIEnv *env, jobject thiz) {
    (void)thiz;
    return call_go_str0(env, goGetProxyGroupsJson);
}

JNIEXPORT jboolean JNICALL BRIDGE(nativeSelectProxy)(JNIEnv *env, jobject thiz, jstring groupName, jstring nodeName) {
    (void)thiz;
    return call_go_bool2(env, groupName, nodeName, goSelectProxy);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeTestGroupDelayJson)(JNIEnv *env, jobject thiz, jstring groupName) {
    (void)thiz;
    return call_go_str1(env, groupName, goTestGroupDelayJson);
}

JNIEXPORT jint JNICALL BRIDGE(nativeTestNodeDelay)(JNIEnv *env, jobject thiz, jstring nodeName) {
    (void)thiz;
    char *n = dup_jstring(env, nodeName);
    int d = goTestNodeDelay(n);
    free(n);
    return (jint)d;
}

JNIEXPORT jstring JNICALL BRIDGE(nativeGetProxyProvidersJson)(JNIEnv *env, jobject thiz) {
    (void)thiz;
    return call_go_str0(env, goGetProxyProvidersJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeUpdateProxyProvider)(JNIEnv *env, jobject thiz, jstring name) {
    (void)thiz;
    return call_go_str1(env, name, goUpdateProxyProvider);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeTestProxyProviderDelayJson)(JNIEnv *env, jobject thiz, jstring name) {
    (void)thiz;
    return call_go_str1(env, name, goTestProxyProviderDelayJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeGetRulesJson)(JNIEnv *env, jobject thiz) {
    (void)thiz;
    return call_go_str0(env, goGetRulesJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeGetRuleProvidersJson)(JNIEnv *env, jobject thiz) {
    (void)thiz;
    return call_go_str0(env, goGetRuleProvidersJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeUpdateRuleProvider)(JNIEnv *env, jobject thiz, jstring name) {
    (void)thiz;
    return call_go_str1(env, name, goUpdateRuleProvider);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeGetConnectionsJson)(JNIEnv *env, jobject thiz) {
    (void)thiz;
    return call_go_str0(env, goGetConnectionsJson);
}

JNIEXPORT void JNICALL BRIDGE(nativeCloseConnection)(JNIEnv *env, jobject thiz, jstring id) {
    (void)thiz;
    call_go_void1(env, id, goCloseConnection);
}

JNIEXPORT void JNICALL BRIDGE(nativeCloseAllConnections)(JNIEnv *env, jobject thiz) {
    (void)env;
    (void)thiz;
    goCloseAllConnections();
}

JNIEXPORT jstring JNICALL BRIDGE(nativeGetLogsJson)(JNIEnv *env, jobject thiz) {
    (void)thiz;
    return call_go_str0(env, goGetLogsJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeGetLogsSinceJson)(JNIEnv *env, jobject thiz, jlong afterId, jlong epoch) {
    (void)thiz;
    return wrap_and_free(env, goGetLogsSinceJson((long long)afterId, (long long)epoch));
}

JNIEXPORT void JNICALL BRIDGE(nativeClearLogs)(JNIEnv *env, jobject thiz) {
    (void)env;
    (void)thiz;
    goClearLogs();
}

JNIEXPORT jboolean JNICALL BRIDGE(nativeSetMode)(JNIEnv *env, jobject thiz, jstring mode) {
    (void)thiz;
    return call_go_bool1(env, mode, goSetMode);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeReadConfigModelJson)(JNIEnv *env, jobject thiz) {
    (void)thiz;
    return call_go_str0(env, goReadConfigModelJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeReadTunBootConfigJson)(JNIEnv *env, jobject thiz) {
    (void)thiz;
    return call_go_str0(env, goReadTunBootConfigJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativePatchSettingsJson)(JNIEnv *env, jobject thiz, jstring settingsJson) {
    (void)thiz;
    return call_go_str1(env, settingsJson, goPatchSettingsJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeUpsertProxyJson)(JNIEnv *env, jobject thiz, jstring oldName, jstring proxyJson) {
    (void)thiz;
    return call_go_str2(env, oldName, proxyJson, goUpsertProxyJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeDeleteProxy)(JNIEnv *env, jobject thiz, jstring name) {
    (void)thiz;
    return call_go_str1(env, name, goDeleteProxy);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeUpsertProxyProviderJson)(JNIEnv *env, jobject thiz, jstring oldName, jstring providerJson) {
    (void)thiz;
    return call_go_str2(env, oldName, providerJson, goUpsertProxyProviderJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeDeleteProxyProvider)(JNIEnv *env, jobject thiz, jstring name) {
    (void)thiz;
    return call_go_str1(env, name, goDeleteProxyProvider);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeUpsertProxyGroupJson)(JNIEnv *env, jobject thiz, jstring oldName, jstring groupJson) {
    (void)thiz;
    return call_go_str2(env, oldName, groupJson, goUpsertProxyGroupJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeDeleteProxyGroup)(JNIEnv *env, jobject thiz, jstring name) {
    (void)thiz;
    return call_go_str1(env, name, goDeleteProxyGroup);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeSaveRulesJson)(JNIEnv *env, jobject thiz, jstring rulesJson) {
    (void)thiz;
    return call_go_str1(env, rulesJson, goSaveRulesJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeUpsertRuleProviderJson)(JNIEnv *env, jobject thiz, jstring oldName, jstring providerJson) {
    (void)thiz;
    return call_go_str2(env, oldName, providerJson, goUpsertRuleProviderJson);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeDeleteRuleProvider)(JNIEnv *env, jobject thiz, jstring name) {
    (void)thiz;
    return call_go_str1(env, name, goDeleteRuleProvider);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeReorderEntities)(JNIEnv *env, jobject thiz, jstring kind, jstring namesJson) {
    (void)thiz;
    return call_go_str2(env, kind, namesJson, goReorderEntities);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeImportRawConfig)(JNIEnv *env, jobject thiz, jstring rawYaml) {
    (void)thiz;
    return call_go_str1(env, rawYaml, goImportRawConfig);
}

JNIEXPORT jstring JNICALL BRIDGE(nativeValidateConfig)(JNIEnv *env, jobject thiz, jstring rawYaml) {
    (void)thiz;
    return call_go_str1(env, rawYaml, goValidateConfig);
}

#endif

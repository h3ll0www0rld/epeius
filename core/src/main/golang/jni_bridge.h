#ifndef EPEIUS_JNI_BRIDGE_H
#define EPEIUS_JNI_BRIDGE_H

#ifdef __cplusplus
extern "C" {
#endif

int epeius_protect_fd(int fd);
char *epeius_resolve_package_name(int protocol, const char *src_ip, int src_port, const char *dst_ip, int dst_port);
void epeius_on_log(const char *level, const char *payload);

#ifdef __cplusplus
}
#endif

#endif

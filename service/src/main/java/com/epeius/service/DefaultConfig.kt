package com.epeius.service

internal const val DEFAULT_CONFIG = """mixed-port: 7890
allow-lan: false
mode: rule
log-level: info
ipv6: true
tcp-concurrent: false
unified-delay: false
find-process-mode: strict
etag-support: true

profile:
  store-selected: true
  store-fake-ip: false

dns:
  enable: false
  listen: 0.0.0.0:1053
  ipv6: false
  enhanced-mode: fake-ip
  fake-ip-range: 198.18.0.1/16
  default-nameserver:
    - 114.114.114.114
    - 223.5.5.5
  nameserver:
    - https://doh.pub/dns-query
    - tls://223.5.5.5:853

tun:
  enable: true
  stack: mixed
  mtu: 9000
  dns-hijack:
    - 0.0.0.0:53

sniffer:
  enable: false
  force-dns-mapping: true
  parse-pure-ip: true
  override-destination: true

proxies: []
proxy-providers: {}
proxy-groups: []
rule-providers: {}
rules:
  - GEOIP,CN,DIRECT
  - MATCH,DIRECT
"""

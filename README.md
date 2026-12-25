# Epeius

A minimalist, Android-only [Mihomo](https://github.com/MetaCubeX/mihomo) proxy client built with Kotlin, Jetpack Compose, and Material 3 Expressive.

## Features

- Single local `config.yaml` with comment- and anchor-preserving edits via Go `yaml.v3`
- Direct in-memory JNI control plane
- Structured editors for DNS, rules, proxy groups, and providers
- Material 3 Expressive UI with Dynamic Color and light/dark themes

## Development

- Environment setup, building, testing, and device debugging: [DEVELOPMENT.md](DEVELOPMENT.md)
- Architecture, module boundaries, and contribution rules: [AGENTS.md](AGENTS.md)

## License

Licensed under the [MIT License](LICENSE).

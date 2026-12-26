package main

import (
	"encoding/json"
	"fmt"

	"gopkg.in/yaml.v3"
)

func ReorderEntities(configPath string, kind string, namesJson string) error {
	var names []string
	if err := json.Unmarshal([]byte(namesJson), &names); err != nil {
		return err
	}
	doc, root, err := loadYamlRoot(configPath)
	if err != nil {
		return err
	}

	switch kind {
	case "proxies", "proxy-groups":
		seq := derefAlias(mapGet(root, kind))
		if seq == nil || seq.Kind != yaml.SequenceNode {
			return nil
		}
		byName := make(map[string]*yaml.Node, len(seq.Content))
		extras := make([]*yaml.Node, 0)
		for _, elem := range seq.Content {
			n := nodeStr(elem, "name", "")
			if n == "" {
				extras = append(extras, elem)
				continue
			}
			if _, exists := byName[n]; exists {
				extras = append(extras, elem)
				continue
			}
			byName[n] = elem
		}
		reordered := make([]*yaml.Node, 0, len(seq.Content))
		used := make(map[string]bool, len(names))
		for _, n := range names {
			if used[n] {
				continue
			}
			if elem, ok := byName[n]; ok {
				reordered = append(reordered, elem)
				used[n] = true
			}
		}
		for _, elem := range seq.Content {
			n := nodeStr(elem, "name", "")
			if n != "" && !used[n] {
				reordered = append(reordered, elem)
				used[n] = true
			}
		}
		reordered = append(reordered, extras...)
		seq.Content = reordered

	case "proxy-providers", "rule-providers":
		m := derefAlias(mapGet(root, kind))
		if m == nil || m.Kind != yaml.MappingNode {
			return nil
		}
		type kv struct {
			k *yaml.Node
			v *yaml.Node
		}
		byKey := make(map[string]kv, len(m.Content)/2)
		order := make([]string, 0, len(m.Content)/2)
		for i := 0; i+1 < len(m.Content); i += 2 {
			key := m.Content[i].Value
			byKey[key] = kv{k: m.Content[i], v: m.Content[i+1]}
			order = append(order, key)
		}
		reordered := make([]*yaml.Node, 0, len(m.Content))
		used := make(map[string]bool, len(names))
		for _, name := range names {
			if used[name] {
				continue
			}
			if pair, ok := byKey[name]; ok {
				reordered = append(reordered, pair.k, pair.v)
				used[name] = true
			}
		}
		for _, key := range order {
			if !used[key] {
				pair := byKey[key]
				reordered = append(reordered, pair.k, pair.v)
				used[key] = true
			}
		}
		m.Content = reordered

	default:
		return fmt.Errorf("unsupported entity kind: %s", kind)
	}

	return saveYamlDocAtomic(configPath, doc)
}

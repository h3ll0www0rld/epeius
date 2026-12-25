package main

import (
	"os"
	"path/filepath"
	"strconv"
	"strings"

	"gopkg.in/yaml.v3"
)

func loadYamlRoot(configPath string) (*yaml.Node, *yaml.Node, error) {
	raw, err := os.ReadFile(configPath)
	if err != nil {
		if os.IsNotExist(err) {
			doc := &yaml.Node{Kind: yaml.DocumentNode}
			root := &yaml.Node{Kind: yaml.MappingNode, Tag: "!!map"}
			doc.Content = []*yaml.Node{root}
			return doc, root, nil
		}
		return nil, nil, err
	}
	return parseYamlRoot(raw)
}

func parseYamlRoot(raw []byte) (*yaml.Node, *yaml.Node, error) {
	var doc yaml.Node
	if len(strings.TrimSpace(string(raw))) == 0 {
		doc.Kind = yaml.DocumentNode
		root := &yaml.Node{Kind: yaml.MappingNode, Tag: "!!map"}
		doc.Content = []*yaml.Node{root}
		return &doc, root, nil
	}
	if err := yaml.Unmarshal(raw, &doc); err != nil {
		return nil, nil, err
	}
	if doc.Kind != yaml.DocumentNode || len(doc.Content) == 0 {
		root := &yaml.Node{Kind: yaml.MappingNode, Tag: "!!map"}
		doc.Kind = yaml.DocumentNode
		doc.Content = []*yaml.Node{root}
		return &doc, root, nil
	}
	root := doc.Content[0]
	if root.Kind != yaml.MappingNode {
		root = &yaml.Node{Kind: yaml.MappingNode, Tag: "!!map"}
		doc.Content[0] = root
	}
	return &doc, root, nil
}

func saveYamlDocAtomic(configPath string, doc *yaml.Node) error {
	if err := os.MkdirAll(filepath.Dir(configPath), 0o755); err != nil {
		return err
	}
	var buf strings.Builder
	enc := yaml.NewEncoder(&buf)
	enc.SetIndent(2)
	if err := enc.Encode(doc); err != nil {
		return err
	}
	if err := enc.Close(); err != nil {
		return err
	}
	tmpPath := configPath + ".tmp"
	if err := os.WriteFile(tmpPath, []byte(buf.String()), 0o600); err != nil {
		return err
	}
	return os.Rename(tmpPath, configPath)
}

func derefAlias(n *yaml.Node) *yaml.Node {
	for n != nil && n.Kind == yaml.AliasNode && n.Alias != nil {
		n = n.Alias
	}
	return n
}

func mapGet(m *yaml.Node, key string) *yaml.Node {
	m = derefAlias(m)
	if m == nil || m.Kind != yaml.MappingNode {
		return nil
	}
	for i := 0; i+1 < len(m.Content); i += 2 {
		if m.Content[i].Value == key {
			return m.Content[i+1]
		}
	}
	return nil
}

func mapEnsureSubmap(m *yaml.Node, key string) *yaml.Node {
	for i := 0; i+1 < len(m.Content); i += 2 {
		if m.Content[i].Value == key {
			v := derefAlias(m.Content[i+1])
			if v != nil && v.Kind == yaml.MappingNode {
				return v
			}
			sub := &yaml.Node{Kind: yaml.MappingNode, Tag: "!!map"}
			m.Content[i+1] = sub
			return sub
		}
	}
	sub := &yaml.Node{Kind: yaml.MappingNode, Tag: "!!map"}
	m.Content = append(m.Content,
		&yaml.Node{Kind: yaml.ScalarNode, Tag: "!!str", Value: key},
		sub,
	)
	return sub
}

func mapSetScalar(m *yaml.Node, key, tag, val string) {
	for i := 0; i+1 < len(m.Content); i += 2 {
		if m.Content[i].Value == key {
			n := m.Content[i+1]
			n.Kind = yaml.ScalarNode
			n.Tag = tag
			n.Value = val
			n.Alias = nil
			n.Content = nil
			return
		}
	}
	m.Content = append(m.Content,
		&yaml.Node{Kind: yaml.ScalarNode, Tag: "!!str", Value: key},
		&yaml.Node{Kind: yaml.ScalarNode, Tag: tag, Value: val},
	)
}

func mapSetStr(m *yaml.Node, key, val string) { mapSetScalar(m, key, "!!str", val) }
func mapSetBool(m *yaml.Node, key string, v bool) {
	mapSetScalar(m, key, "!!bool", strconv.FormatBool(v))
}
func mapSetInt(m *yaml.Node, key string, v int) { mapSetScalar(m, key, "!!int", strconv.Itoa(v)) }

func mapDelete(m *yaml.Node, key string) {
	if m == nil || m.Kind != yaml.MappingNode {
		return
	}
	for i := 0; i+1 < len(m.Content); i += 2 {
		if m.Content[i].Value == key {
			m.Content = append(m.Content[:i], m.Content[i+2:]...)
			return
		}
	}
}

func mapSetStrList(m *yaml.Node, key string, items []string) {
	seq := &yaml.Node{Kind: yaml.SequenceNode, Tag: "!!seq"}
	for _, s := range items {
		seq.Content = append(seq.Content, &yaml.Node{Kind: yaml.ScalarNode, Tag: "!!str", Value: s})
	}
	for i := 0; i+1 < len(m.Content); i += 2 {
		if m.Content[i].Value == key {
			m.Content[i+1] = seq
			return
		}
	}
	m.Content = append(m.Content,
		&yaml.Node{Kind: yaml.ScalarNode, Tag: "!!str", Value: key},
		seq,
	)
}

func mapSetStrMap(m *yaml.Node, key string, entries map[string]string) {
	sub := &yaml.Node{Kind: yaml.MappingNode, Tag: "!!map"}
	for k, v := range entries {
		sub.Content = append(sub.Content,
			&yaml.Node{Kind: yaml.ScalarNode, Tag: "!!str", Value: k},
			&yaml.Node{Kind: yaml.ScalarNode, Tag: "!!str", Value: v},
		)
	}
	for i := 0; i+1 < len(m.Content); i += 2 {
		if m.Content[i].Value == key {
			m.Content[i+1] = sub
			return
		}
	}
	m.Content = append(m.Content,
		&yaml.Node{Kind: yaml.ScalarNode, Tag: "!!str", Value: key},
		sub,
	)
}

func nodeStr(m *yaml.Node, key, def string) string {
	v := derefAlias(mapGet(m, key))
	if v == nil || v.Kind != yaml.ScalarNode {
		return def
	}
	return v.Value
}

func nodeBool(m *yaml.Node, key string, def bool) bool {
	v := derefAlias(mapGet(m, key))
	if v == nil || v.Kind != yaml.ScalarNode {
		return def
	}
	b, err := strconv.ParseBool(v.Value)
	if err != nil {
		return def
	}
	return b
}

func nodeInt(m *yaml.Node, key string, def int) int {
	v := derefAlias(mapGet(m, key))
	if v == nil || v.Kind != yaml.ScalarNode {
		return def
	}
	i, err := strconv.Atoi(v.Value)
	if err != nil {
		return def
	}
	return i
}

func nodeStrList(m *yaml.Node, key string, def []string) []string {
	v := derefAlias(mapGet(m, key))
	if v == nil || v.Kind != yaml.SequenceNode {
		if def == nil {
			return []string{}
		}
		return def
	}
	out := make([]string, 0, len(v.Content))
	for _, elem := range v.Content {
		elem = derefAlias(elem)
		if elem != nil && elem.Kind == yaml.ScalarNode {
			out = append(out, elem.Value)
		}
	}
	return out
}

func nodeStrMap(m *yaml.Node, key string) map[string]string {
	out := map[string]string{}
	v := derefAlias(mapGet(m, key))
	if v == nil || v.Kind != yaml.MappingNode {
		return out
	}
	for i := 0; i+1 < len(v.Content); i += 2 {
		k := v.Content[i].Value
		val := derefAlias(v.Content[i+1])
		if val == nil {
			continue
		}
		if val.Kind == yaml.ScalarNode {
			out[k] = val.Value
		} else if val.Kind == yaml.SequenceNode && len(val.Content) > 0 {
			parts := make([]string, 0, len(val.Content))
			for _, item := range val.Content {
				item = derefAlias(item)
				if item != nil && item.Kind == yaml.ScalarNode {
					parts = append(parts, item.Value)
				}
			}
			out[k] = strings.Join(parts, ",")
		}
	}
	return out
}

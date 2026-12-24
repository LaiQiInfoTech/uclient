package cn.firco.uclient.value.ipdeep;

import java.util.List;

public record IpdeepAreaNode(String code, String name, int level, List<IpdeepAreaNode> children) {
    public IpdeepAreaNode {
        children = List.copyOf(children);
    }
}

import React from "react";
import CodeBlock from "@theme/CodeBlock";
import samples from "../../.generated/samples.json";

export default function Example({name}) {
  return <>
    <CodeBlock language="java" title={name + ".java"}>{samples[name]}</CodeBlock>
    <a download href={"/downloads/" + name + ".java"}>Download {name}.java ↓</a>
  </>;
}

import React, {createContext, useContext, useEffect, useId, useMemo, useRef, useState} from "react";
import {ReactFlow, Handle, Position} from "@xyflow/react";
import "@xyflow/react/base.css";
import {stories, model} from "./flow-model";
import "./flow.css";

const SelectStep = createContext(null);

function GuideNode({data}) {
  const change = useContext(SelectStep);
  const label = <><b>{data.label}</b><small>{data.detail}</small>
    {data.label === "JavaFX scene" && <span className="scene-split" aria-hidden="true"/>}
  </>;
  return <div className={"guide-node" + (data.active ? " on" : "")}>
    {data.hasInput && <Handle type="target" position={Position.Top} isConnectable={false}/>}
    {data.select === undefined ? <div>{label}</div> :
      <button type="button" className="nodrag" onClick={() => change(data.select)}>{label}</button>}
    {data.hasOutput && <Handle type="source" position={Position.Bottom} isConnectable={false}/>}
  </div>;
}

const nodeTypes = {guide:GuideNode};

function Panels({stage, selection, select}) {
  const panel = (id, name) => selection === undefined ? <span key={id}>{name}</span> :
    <button key={id} type="button" aria-pressed={id === selection} onClick={() => select(id)}>{name}</button>;
  return <div className={"graph-layout stage-" + stage}>
    {stage === 2 && panel(0,"Project")}
    <div>{panel(1,"Editor")}{stage > 0 && panel(2,"Console")}</div>
  </div>;
}

export default function Flow({story}) {
  const spec = stories[story];
  const [step, setStep] = useState(0);
  const [width, setWidth] = useState(320);
  const frame = useRef(null);
  const id = useId();
  useEffect(() => {
    const observer = new ResizeObserver(([entry]) => {
      if (entry.contentRect.width > 0) setWidth(Math.floor(entry.contentRect.width));
    });
    observer.observe(frame.current);
    return () => observer.disconnect();
  }, []);
  const {nodes, edges, height} = useMemo(() => model(story,step,width), [story,step,width]);
  return <figure className="guide-flow" aria-labelledby={id}>
    <div className="flow-top">
      <strong id={id}>{spec.title}</strong>
      {story !== "user-guide" && <div role="group" aria-label={spec.title}>
        {spec.options.map((option,i) => <button key={option} type="button" aria-pressed={i===step}
          onClick={() => setStep(i)}>{option}</button>)}
      </div>}
    </div>
    {spec.preview && <Panels stage={spec.preview(step)} selection={story === "user-guide" ? step : undefined} select={setStep}/>}
    <div className="flow-frame" ref={frame} style={{height}}>
      <SelectStep.Provider value={setStep}>
        <ReactFlow id={"snapfx-" + story} nodes={nodes} edges={edges} nodeTypes={nodeTypes}
          width={width} height={height} nodesDraggable={false} nodesConnectable={false}
          elementsSelectable={false} nodesFocusable={false} edgesFocusable={false}
          panOnDrag={false} panOnScroll={false} preventScrolling={false}
          zoomOnScroll={false} zoomOnPinch={false} zoomOnDoubleClick={false}
          selectionKeyCode={null} panActivationKeyCode={null} zoomActivationKeyCode={null}/>
      </SelectStep.Provider>
    </div>
    <figcaption aria-live="polite"><b>{spec.options[step]}</b> · {spec.notes[step]}</figcaption>
  </figure>;
}

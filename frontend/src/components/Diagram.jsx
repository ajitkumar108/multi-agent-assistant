const W = 900;
const GAP = 14;

function fit(text, w) {
  const max = Math.max(4, Math.floor((w - 16) / 7));
  return text.length > max ? text.slice(0, max - 1) + '\u2026' : text;
}

function Node({ x, y, w, h, title, sub, kind, on }) {
  return (
    <g className={`node ${kind || ''} ${on ? 'on' : ''}`}>
      <rect x={x} y={y} width={w} height={h} rx={8} />
      <text x={x + w / 2} y={y + (sub ? h / 2 - 8 : h / 2)} textAnchor="middle" dominantBaseline="central" className="t">
        {fit(title, w)}
      </text>
      {sub && (
        <text x={x + w / 2} y={y + h / 2 + 10} textAnchor="middle" dominantBaseline="central" className="s">
          {fit(sub, w)}
        </text>
      )}
    </g>
  );
}

function Edge({ d, on }) {
  return <path d={d} className={`edge ${on ? 'on' : ''}`} markerEnd={`url(#${on ? 'ah-on' : 'ah'})`} />;
}

/** Layout is computed from the agent list, so new YAML-defined agents appear with no UI change. */
export default function Diagram({ agents, active, running }) {
  const N = Math.max(agents.length, 1);
  const colW = (W - 60 - GAP * (N - 1)) / N;
  const maxTools = Math.max(1, ...agents.map((a) => a.tools.length));
  const agY = 210;
  const agH = 56 + maxTools * 34 + 8;
  const ansY = agY + agH + 52;
  const H = ansY + 52;
  const n = (id) => active.nodes.has(id);
  const e = (id) => active.edges.has(id);

  return (
    <svg
      viewBox={`0 0 ${W} ${H}`}
      className={running ? 'running' : ''}
      role="img"
      aria-label="Architecture diagram of the supervisor, sub-agents and tools"
    >
      <defs>
        {['ah', 'ah-on'].map((id) => (
          <marker key={id} id={id} viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse">
            <path d="M1 1L9 5L1 9" fill="none" className={id} />
          </marker>
        ))}
      </defs>

      <Edge d={`M${W / 2} 46 L${W / 2} 88`} on={e('user')} />
      <Node x={W / 2 - 90} y={10} w={180} h={36} title="User query" on={n('user')} />
      <Node
        x={30} y={88} w={W - 60} h={70} kind="sup" on={n('sup')}
        title="Supervisor agent"
        sub={`LLM + registry of ${agents.length} agents + routing prompt with examples`}
      />

      {agents.map((a, i) => {
        const x = 30 + i * (colW + GAP);
        const cx = x + colW / 2;
        const by = agY + agH;
        return (
          <g key={a.name}>
            <Edge d={`M${cx} 158 L${cx} ${agY}`} on={e('in:' + a.name)} />
            <g className={`node agent ${n('agent:' + a.name) ? 'on' : ''}`}>
              <title>{a.description}</title>
              <rect x={x} y={agY} width={colW} height={agH} rx={12} />
              <text x={cx} y={agY + 20} textAnchor="middle" dominantBaseline="central" className="t">{fit(a.name, colW)}</text>
              <text x={cx} y={agY + 38} textAnchor="middle" dominantBaseline="central" className="s">ReAct agent</text>
            </g>
            {a.tools.map((t, j) => (
              <Node
                key={t} x={x + 10} y={agY + 52 + j * 34} w={colW - 20} h={28}
                title={t} kind="tool" on={n(`tool:${a.name}:${t}`)}
              />
            ))}
            <Edge
              d={`M${cx} ${by} L${cx} ${by + 26} L${W / 2} ${by + 26} L${W / 2} ${ansY}`}
              on={e('out:' + a.name)}
            />
          </g>
        );
      })}

      <Node x={W / 2 - 90} y={ansY} w={180} h={36} title="Final answer" on={n('ans')} />
    </svg>
  );
}

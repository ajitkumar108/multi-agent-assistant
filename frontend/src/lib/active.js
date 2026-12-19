/**
 * Pure function: trace events -> which diagram nodes/edges are lit.
 * Ids: nodes  'user' | 'sup' | 'ans' | 'agent:<name>' | 'tool:<agent>:<tool>'
 *      edges  'user' | 'in:<agent>' | 'out:<agent>'
 */
export function deriveActive(events) {
  const nodes = new Set();
  const edges = new Set();
  for (const e of events) {
    if (e.kind === 'routing') {
      nodes.add('user'); edges.add('user'); nodes.add('sup');
      edges.add('in:' + e.content.split(' ')[0]);
    } else if (e.kind === 'thought') {
      nodes.add('agent:' + e.actor);
    } else if (e.kind === 'action') {
      nodes.add('agent:' + e.actor);
      nodes.add('tool:' + e.actor + ':' + e.content.split('(')[0]);
    } else if (e.kind === 'answer') {
      if (e.actor === 'supervisor') { nodes.add('sup'); nodes.add('ans'); }
      else { nodes.add('agent:' + e.actor); edges.add('out:' + e.actor); }
    }
  }
  return { nodes, edges };
}

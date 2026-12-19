export default function AnswerCard({ answer }) {
  if (!answer) return null;
  return (
    <section className="card" aria-live="polite">
      <h2>Answer</h2>
      <div>
        {answer.needsClarification && <span className="pill warn">Needs more detail</span>}
        {(answer.routedTo || []).map((n) => (
          <span key={n} className="pill">Routed to {n}</span>
        ))}
      </div>
      <p className="answerText">{answer.answer}</p>
    </section>
  );
}

import { Link } from 'react-router-dom';
import { api } from '../api/client';
import { Empty, ErrorBox, Loading, PageHeader, StatusPill, useAsync } from '../components/ui';

export default function TimelinePage() {
  const timeline = useAsync(() => api.timeline(), []);
  const entries = (timeline.data ?? []).slice().sort((a, b) => (a.periodStartYear ?? 9999) - (b.periodStartYear ?? 9999));

  return (
    <div className="page">
      <PageHeader
        eyebrow="CHRONOLOGY"
        title="Archive timeline"
        subtitle="Dated artifacts placed in chronological context across collections."
      />
      {timeline.loading && <Loading />}
      {timeline.error && <ErrorBox message={timeline.error} />}
      {timeline.data && entries.length === 0 && <Empty title="No dated artifacts" hint="Add period start and end years to artifacts." />}
      {entries.length > 0 && (
        <div className="timeline">
          {entries.map((e) => (
            <div key={e.id} className="timeline-item">
              <div className="timeline-year">{e.periodStartYear ?? '—'}</div>
              <div className="timeline-marker" />
              <div className="timeline-card">
                <div className="record-top">
                  <Link to={`/artifacts/${e.id}`} className="strong-link">{e.title}</Link>
                  <StatusPill value={e.artifactType} tone="violet" />
                </div>
                <div className="muted small">{e.periodLabel ?? 'undated'} · {e.originPlace ?? 'unknown origin'} · {e.collectionName ?? 'no collection'}</div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

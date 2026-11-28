import { EmptyState, PageHeader } from '../../ui/index.js'
import { useServerResource } from '../api/use-server-resource.js'
import { queryString } from '../api/api-client.js'
import { ResourceState } from '../components/ServerResourceControls.jsx'

export function ServerHomePage() {
  const resource = useServerResource('/subjects' + queryString({ limit: 5, offset: 0 }))
  return (
    <>
      <PageHeader
        title="Môn học phụ trách"
        actions={<a href="#/app/courses">Tất cả môn học →</a>}
      />
      <ResourceState resource={resource}>
        {data => (
          <>
            <div className="server-course-list">
              {(data.items || []).map(row => (
                <article key={row.subject_id}>
                  <a href={`#/app/courses/${encodeURIComponent(row.subject_id)}`}>
                    <h2>{row.subject_name}</h2>
                  </a>
                  <p>
                    {row.subject_id} · {row.time_slot || 'Chưa có lịch học'}
                  </p>
                  <div className="ui-actions">
                    <a
                      className="ui-button ui-button--primary"
                      href={`#/app/attendance?course=${encodeURIComponent(row.subject_id)}`}
                    >
                      Mở điểm danh →
                    </a>
                    <a
                      className="ui-button ui-button--secondary"
                      href={`#/app/courses/${encodeURIComponent(row.subject_id)}`}
                    >
                      Danh sách lớp
                    </a>
                  </div>
                </article>
              ))}
            </div>
            {!data.items?.length && (
              <EmptyState
                title="Chưa có môn học được phân công"
                action={<a href="#/app/courses">Xem môn học</a>}
              />
            )}
          </>
        )}
      </ResourceState>
    </>
  )
}

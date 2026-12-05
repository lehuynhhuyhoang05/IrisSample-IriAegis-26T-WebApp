import { EmptyState, PageHeader } from '../../ui/index.js'
import { useServerResource } from '../api/use-server-resource.js'
import { queryString } from '../api/api-client.js'
import { ResourceState } from '../components/ServerResourceControls.jsx'

export function ServerHomePage() {
  const resource = useServerResource('/subjects' + queryString({ limit: 10, offset: 0 }))
  return (
    <>
      <PageHeader
        title="Môn học phụ trách"
        actions={
          <a className="ui-button ui-button--secondary" href="#/app/courses">
            Tất cả môn học →
          </a>
        }
      />
      <ResourceState resource={resource}>
        {data => (
          <>
            {data.items?.length ? (
              <div className="server-course-rows">
                {data.items.map(row => (
                  <article className="server-course-row" key={row.subject_id}>
                    <div className="server-course-row-info">
                      <div className="server-course-title-row">
                        <span className="server-course-code">{row.subject_id}</span>
                        <h2>
                          <a href={`#/app/courses/${encodeURIComponent(row.subject_id)}`}>
                            {row.subject_name}
                          </a>
                        </h2>
                      </div>
                      {row.time_slot && <p>{row.time_slot}</p>}
                    </div>
                    <div className="ui-actions">
                      <a
                        className="ui-button ui-button--secondary"
                        href={`#/app/courses/${encodeURIComponent(row.subject_id)}`}
                      >
                        Danh sách lớp
                      </a>
                      <a
                        className="ui-button ui-button--primary"
                        href={`#/app/attendance?course=${encodeURIComponent(row.subject_id)}`}
                      >
                        Mở điểm danh →
                      </a>
                    </div>
                  </article>
                ))}
              </div>
            ) : (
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

import { ArrowRight } from '../../ui/icons.js'
import { Button, EmptyState, PageHeader } from '../../ui/index.js'
import { useDemo } from '../data/DemoProvider.jsx'
import { coursesFor, roster, scheduledOn, today } from '../data/demo-domain.js'
import { go } from '../components/DemoControls.jsx'

export function DemoHomePage() {
  const { db, actor } = useDemo()
  const courses = coursesFor(db, actor),
    date = today()
  const sessions = courses.flatMap(c =>
    scheduledOn(c, date).map(s => ({
      id: s.id,
      course: c,
      schedule: s,
      roster: roster(db, c, date, s.id),
    }))
  )
  return (
    <>
      <PageHeader
        title="Hôm nay"
        description={new Date(`${date}T12:00:00`).toLocaleDateString('vi-VN', {
          weekday: 'long',
          day: 'numeric',
          month: 'long',
        })}
      />
      <section className="portal-today">
        <div className="portal-section-heading">
          <h2>Lịch dạy hôm nay</h2>
          <span>{sessions.length} ca học</span>
        </div>
        {sessions.length ? (
          sessions.map(session => {
            const done = session.roster.filter(r => r.record).length
            return (
              <article className="portal-session-row" key={session.id}>
                <div className="portal-session-time">
                  <strong>{session.schedule.start}</strong>
                  <span>{session.schedule.end}</span>
                </div>
                <div className="portal-session-body">
                  <a href={`#/app/courses/${session.course.id}`}>
                    <h3>{session.course.name}</h3>
                  </a>
                  <p>
                    {session.course.id} · {session.course.room || 'Chưa có phòng'} ·{' '}
                    {session.roster.length} sinh viên
                  </p>
                  <div
                    className="portal-progress"
                    role="progressbar"
                    aria-label={`Điểm danh ${session.course.name}`}
                    aria-valuemin={0}
                    aria-valuemax={session.roster.length || 1}
                    aria-valuenow={done}
                  >
                    <span
                      style={{
                        width: `${session.roster.length ? (done * 100) / session.roster.length : 0}%`,
                      }}
                    />
                  </div>
                  <small>
                    {done}/{session.roster.length} đã điểm danh
                  </small>
                </div>
                <Button
                  variant="secondary"
                  icon={ArrowRight}
                  onClick={() =>
                    go(
                      `attendance?${new URLSearchParams({ course: session.course.id, date, schedule: session.schedule.id })}`
                    )
                  }
                >
                  Vào lớp
                </Button>
              </article>
            )
          })
        ) : (
          <EmptyState
            title="Hôm nay chưa có lịch học"
            action={
              <Button variant="secondary" onClick={() => go('courses')}>
                Xem môn học
              </Button>
            }
          >
            Kiểm tra ngày học kỳ hoặc bổ sung ca học trong chi tiết môn.
          </EmptyState>
        )}
      </section>
    </>
  )
}

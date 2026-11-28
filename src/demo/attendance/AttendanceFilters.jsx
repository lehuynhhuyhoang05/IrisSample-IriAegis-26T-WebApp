import { useState } from 'react'
import { Field } from '../../ui/index.js'
import { useDemo } from '../data/DemoProvider.jsx'
import { coursesFor, localDate, scheduledOn, today } from '../data/demo-domain.js'

export function useCourseFilter(initial, params) {
  const { db, actor } = useDemo(),
    courses = coursesFor(db, actor)
  const [courseId, setCourseId] = useState(initial || courses[0]?.id || '')
  const [date, setDate] = useState(() => {
      const value = params?.get('date') || ''
      const parsed = new Date(`${value}T12:00:00`)
      return /^\d{4}-\d{2}-\d{2}$/.test(value) &&
        !Number.isNaN(parsed.getTime()) &&
        localDate(parsed) === value
        ? value
        : today()
    }),
    [scheduleId, setScheduleId] = useState(params?.get('schedule') || '')
  const course = courses.find(c => c.id === courseId),
    schedules = scheduledOn(course, date)
  const selected = schedules.find(s => s.id === scheduleId) || schedules[0]
  return {
    courses,
    course,
    courseId,
    setCourseId,
    date,
    setDate,
    schedules,
    selected,
    setScheduleId,
  }
}

export function Filters({ filter, includeSession = true }) {
  return (
    <div className="portal-filter-grid">
      <Field
        as="select"
        label="Môn học"
        value={filter.courseId}
        onChange={e => filter.setCourseId(e.target.value)}
        options={[
          { value: '', label: 'Chọn môn học' },
          ...filter.courses.map(c => ({ value: c.id, label: `${c.id} · ${c.name}` })),
        ]}
      />
      {includeSession && (
        <>
          <Field
            type="date"
            label="Ngày học"
            value={filter.date}
            onChange={e => filter.setDate(e.target.value)}
          />
          <Field
            as="select"
            label="Ca học"
            value={filter.selected?.id || ''}
            onChange={e => filter.setScheduleId(e.target.value)}
            options={
              filter.schedules.length
                ? filter.schedules.map(s => ({ value: s.id, label: `${s.start}–${s.end}` }))
                : [{ value: '', label: 'Không có ca học ngày này' }]
            }
          />
        </>
      )}
    </div>
  )
}

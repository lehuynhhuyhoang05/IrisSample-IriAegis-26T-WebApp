import { useState } from 'react'
import {
  Badge,
  Button,
  DataTable,
  EmptyState,
  Field,
  PageHeader,
  SearchField,
} from '../../ui/index.js'
import { Edit2, Plus, Trash2 } from '../../ui/icons.js'
import { useServer } from '../auth/ServerSessionProvider.jsx'
import { queryString } from '../api/api-client.js'
import { useServerResource } from '../api/use-server-resource.js'
import { Pager, ResourceState, ServerConfirm } from '../components/ServerResourceControls.jsx'
import { CsvImportDialog } from '../jobs/CsvImportDialog.jsx'
import { sortValue } from '../api/api-contract.js'
import { entities } from './catalog-entities.js'
import { ServerEntityForm } from './ServerEntityForm.jsx'

export function ServerCatalogPage({ entity, params }) {
  const config = entities[entity],
    { api, actor } = useServer()
  const [query, setQuery] = useState(params.get('q') || ''),
    [search, setSearch] = useState(params.get('q') || ''),
    [offset, setOffset] = useState(Number(params.get('offset')) || 0)
  const [sort, setSort] = useState(params.get('sort') || ''),
    [status, setStatus] = useState(params.get('status') || ''),
    [instructor, setInstructor] = useState(params.get('instructor_id') || ''),
    [role, setRole] = useState(params.get('role') || '')
  const [form, setForm] = useState(null),
    [removing, setRemoving] = useState(null),
    [importing, setImporting] = useState(false),
    [message, setMessage] = useState('')
  const filters = {
    sort,
    ...(entity === 'courses'
      ? { status, instructor_id: instructor }
      : entity === 'admins'
        ? { role }
        : {}),
  }
  const resource = useServerResource(
    config.path + queryString({ q: search, limit: 25, offset, ...filters, sort: sortValue(sort) })
  )
  const returnPath = `#/app/${entity}${queryString({ q: search, offset, ...filters })}`
  const remember = (q, next) => {
    setSearch(q)
    setOffset(next)
    window.history.replaceState(
      null,
      '',
      `#/app/${entity}${queryString({ q, offset: next, ...filters })}`
    )
  }
  const mayCreate = entity !== 'admins' || actor.role === 'SUPER_ADMIN'
  const sortKeys =
    entity === 'courses'
      ? [
          ['subject_id', 'Mã môn'],
          ['subject_name', 'Tên môn'],
          ['updated_at', 'Ngày cập nhật'],
        ]
      : [
          [config.key, 'Mã'],
          ['full_name', 'Họ tên'],
          ['updated_at', 'Ngày cập nhật'],
        ]
  return (
    <>
      <PageHeader
        title={config.label}
        actions={
          mayCreate && (
            <>
              <Button variant="secondary" onClick={() => setImporting(true)}>
                Nhập CSV
              </Button>
              <Button icon={Plus} onClick={() => setForm({})}>
                Thêm {config.single}
              </Button>
            </>
          )
        }
      />
      {message && (
        <p role="status" className="server-feedback">
          {message}
        </p>
      )}
      <form
        className="server-search"
        onSubmit={event => {
          event.preventDefault()
          remember(query, 0)
        }}
      >
        <SearchField
          value={query}
          onChange={event => setQuery(event.target.value)}
          placeholder={`Tìm mã hoặc tên ${config.single}…`}
        />
        <Button variant="secondary" type="submit">
          Tìm kiếm
        </Button>
      </form>
      <details className="server-filters">
        <summary>Lọc và sắp xếp</summary>
        <div className="portal-form">
          <Field
            label="Sắp xếp"
            as="select"
            value={sort}
            onChange={e => {
              setSort(e.target.value)
              setOffset(0)
            }}
            options={[
              { value: '', label: 'Mặc định của server' },
              ...sortKeys.flatMap(([value, label]) => [
                { value, label: `${label} tăng dần` },
                { value: `-${value}`, label: `${label} giảm dần` },
              ]),
            ]}
          />
          {entity === 'courses' && (
            <>
              <Field
                label="Trạng thái môn"
                value={status}
                onChange={e => {
                  setStatus(e.target.value)
                  setOffset(0)
                }}
              />
              <Field
                label="Mã giảng viên phụ trách"
                value={instructor}
                onChange={e => {
                  setInstructor(e.target.value)
                  setOffset(0)
                }}
              />
            </>
          )}
          {entity === 'admins' && actor.role === 'SUPER_ADMIN' && (
            <Field
              label="Lọc vai trò"
              as="select"
              value={role}
              onChange={e => {
                setRole(e.target.value)
                setOffset(0)
              }}
              options={[
                { value: '', label: 'Tất cả vai trò' },
                { value: 'ADMIN', label: 'Giảng viên / Admin' },
                { value: 'SUPER_ADMIN', label: 'Super Admin' },
              ]}
            />
          )}
        </div>
      </details>
      <ResourceState resource={resource}>
        {data => (
          <>
            <DataTable
              variant="server-directory"
              caption={config.label}
              rowKey={config.key}
              rows={data.items || []}
              columns={[
                {
                  key: config.name,
                  label: entity === 'courses' ? 'Môn học' : 'Họ tên',
                  render: row => (
                    <span>
                      <a
                        href={`#/app/${entity}/${encodeURIComponent(row[config.key])}?return=${encodeURIComponent(returnPath)}`}
                      >
                        {row[config.name] || row[config.key]}
                      </a>
                      <small className="portal-block-muted">{row[config.key]}</small>
                    </span>
                  ),
                },
                {
                  key: entity === 'courses' ? 'time_slot' : 'email',
                  label: entity === 'courses' ? 'Lịch học' : 'Email',
                },
                ...(entity === 'students'
                  ? [
                      {
                        key: 'has_face_template',
                        label: 'Khuôn mặt',
                        render: row =>
                          row.has_face_template ? (
                            <Badge tone="success">
                              {row.face_locked ? 'Đã đăng ký · Khóa' : 'Đã đăng ký'}
                            </Badge>
                          ) : (
                            <Badge>Chưa có</Badge>
                          ),
                      },
                    ]
                  : []),
                ...(entity === 'admins'
                  ? [
                      {
                        key: 'role',
                        label: 'Vai trò',
                        render: row => (
                          <Badge>{row.role === 'SUPER_ADMIN' ? 'Super Admin' : 'Giảng viên'}</Badge>
                        ),
                      },
                    ]
                  : [
                      {
                        key: 'actions',
                        label: 'Thao tác',
                        render: row => (
                          <div className="ui-actions">
                            <Button
                              variant="quiet"
                              icon={Edit2}
                              aria-label={`Sửa ${row[config.key]}`}
                              onClick={() => setForm(row)}
                            >
                              Sửa
                            </Button>
                            <Button
                              variant="quiet"
                              icon={Trash2}
                              aria-label={`Xóa ${row[config.key]}`}
                              onClick={() => setRemoving(row)}
                            >
                              Xóa
                            </Button>
                          </div>
                        ),
                      },
                    ]),
              ]}
              empty={
                <EmptyState
                  title={search ? 'Không tìm thấy kết quả' : `Chưa có ${config.single}`}
                  action={
                    (mayCreate || search) && (
                      <Button
                        variant="secondary"
                        onClick={() => (search ? (setQuery(''), remember('', 0)) : setForm({}))}
                      >
                        {search ? 'Xóa tìm kiếm' : `Thêm ${config.single}`}
                      </Button>
                    )
                  }
                />
              }
            />
            <Pager total={data.total} offset={offset} onChange={value => remember(search, value)} />
          </>
        )}
      </ResourceState>
      {form && (
        <ServerEntityForm
          entity={entity}
          row={form[config.key] ? form : null}
          onClose={() => setForm(null)}
          onSaved={() => {
            setForm(null)
            setMessage('Đã lưu lên server.')
            resource.reload()
          }}
        />
      )}
      {removing && (
        <ServerConfirm
          title={`Xóa ${removing[config.name]}?`}
          description="Bản ghi sẽ được xóa mềm trên server. Thao tác này khác với bỏ sinh viên khỏi một môn học."
          onClose={() => setRemoving(null)}
          onConfirm={async signal => {
            await api.request(`${config.path}/${encodeURIComponent(removing[config.key])}`, {
              method: 'DELETE',
              signal,
            })
            setMessage('Đã xóa bản ghi.')
            resource.reload()
          }}
        />
      )}
      {importing && (
        <CsvImportDialog
          type={entity === 'courses' ? 'subjects' : entity === 'admins' ? 'admin' : 'students'}
          onClose={() => {
            setImporting(false)
            resource.reload()
          }}
        />
      )}
    </>
  )
}

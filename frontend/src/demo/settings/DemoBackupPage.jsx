import { useState } from 'react'
import { Download, Save, Trash2 } from '../../ui/icons.js'
import {
  Button,
  DataTable,
  EmptyState,
  Field,
  IconButton,
  Notice,
  PageHeader,
} from '../../ui/index.js'
import { useDemo } from '../data/DemoProvider.jsx'
import { useTask } from '../../shared/use-task.js'
import { dateLabel, isSuper, uid, validateBackup } from '../data/demo-domain.js'
import { Confirm, ErrorNotice } from '../components/DemoControls.jsx'
import { download } from '../../shared/csv.js'
import { decryptBackup, encryptBackup } from './backup-crypto.js'

export function DemoBackupPage() {
  const { db, actor, persist, logout } = useDemo(),
    task = useTask()
  const [backups, setBackups] = useState([]),
    [confirm, setConfirm] = useState(null),
    [incoming, setIncoming] = useState(null)
  const [encrypted, setEncrypted] = useState(false),
    [backupPassword, setBackupPassword] = useState(''),
    [restorePassword, setRestorePassword] = useState('')
  if (!isSuper(actor))
    return (
      <Notice tone="warning" title="Không có quyền">
        Sao lưu và khôi phục dành cho Super Admin.
      </Notice>
    )
  const snapshot = () => ({
    format: 'iriaegis-web-demo',
    createdAt: new Date().toISOString(),
    data: structuredClone(db),
  })
  async function exportBackup(backup) {
    const file = encrypted ? await encryptBackup(backup, backupPassword) : backup
    download(
      JSON.stringify(file, null, 2),
      `iriaegis-demo-${backup.createdAt.replace(/[:.]/g, '-')}.json`,
      'application/json'
    )
  }
  return (
    <>
      <PageHeader
        title="Sao lưu & khôi phục"
        actions={
          <Button icon={Save} onClick={() => setConfirm({ kind: 'create' })}>
            Tạo bản sao lưu
          </Button>
        }
      />
      <section className="portal-section">
        <label className="portal-check">
          <input
            type="checkbox"
            checked={encrypted}
            onChange={e => setEncrypted(e.target.checked)}
          />
          Mã hóa file khi tải xuống
        </label>
        {encrypted && (
          <Field
            label="Mật khẩu file sao lưu"
            type="password"
            autoComplete="new-password"
            minLength={8}
            value={backupPassword}
            onChange={e => setBackupPassword(e.target.value)}
            hint="Ít nhất 8 ký tự. Đây là mật khẩu file, có thể khác mật khẩu tài khoản."
          />
        )}
        <details className="portal-file-help">
          <summary>Thông tin file sao lưu</summary>
          <p>
            File JSON của bản Web; không dùng để khôi phục trên Android. Bật mã hóa để đặt mật khẩu
            file. Danh sách bản sao lưu chỉ giữ trong phiên này.
          </p>
        </details>
        <ErrorNotice error={task.error} />
      </section>
      <DataTable
        caption="Bản sao lưu phiên hiện tại"
        rows={backups}
        columns={[
          {
            key: 'id',
            label: 'Bản sao lưu',
            render: b => (
              <span>
                <strong>Bản demo {dateLabel(b.createdAt.slice(0, 10))}</strong>
                <small className="portal-block-muted">
                  {new Date(b.createdAt).toLocaleTimeString('vi-VN')}
                </small>
              </span>
            ),
          },
          {
            key: 'size',
            label: 'Dữ liệu',
            render: b => `${b.data.students.length} sinh viên · ${b.data.courses.length} môn`,
          },
          {
            key: 'actions',
            label: 'Thao tác',
            render: b => (
              <div className="ui-actions">
                <IconButton
                  label="Tải bản sao lưu"
                  icon={Download}
                  onClick={() => task.run(() => exportBackup(b))}
                />
                <Button variant="quiet" onClick={() => setConfirm({ kind: 'restore', backup: b })}>
                  Khôi phục
                </Button>
                <IconButton
                  label="Xóa bản sao lưu"
                  icon={Trash2}
                  onClick={() => setConfirm({ kind: 'delete', backup: b })}
                />
              </div>
            ),
          },
        ]}
        empty={
          <EmptyState title="Chưa có bản sao lưu trong phiên">
            Tạo bản sao lưu hoặc nhập file JSON đã tải trước đó.
          </EmptyState>
        }
      />
      <div className="ui-actions">
        <Button
          variant="quiet"
          disabled={!backups.length}
          onClick={() => setConfirm({ kind: 'deleteAll' })}
        >
          Xóa tất cả bản sao lưu trong phiên
        </Button>
      </div>
      <section className="portal-section portal-form">
        <h2>Khôi phục từ file</h2>
        <Field
          label="Mật khẩu file (nếu đã mã hóa)"
          type="password"
          autoComplete="off"
          value={restorePassword}
          onChange={e => {
            setRestorePassword(e.target.value)
            setIncoming(null)
          }}
        />
        <Field
          type="file"
          label="Chọn file JSON Web demo (tối đa 8 MB)"
          accept=".json,application/json"
          onChange={e => {
            const file = e.target.files?.[0]
            if (!file) return
            setIncoming(null)
            task.run(async signal => {
              if (file.size > 8000000) throw new Error('File quá lớn, tối đa 8 MB.')
              const value = await decryptBackup(JSON.parse(await file.text()), restorePassword)
              const data = validateBackup(value)
              setIncoming({ ...value, data })
            })
            e.target.value = ''
          }}
        />
        {incoming && (
          <Notice tone="info" title="File đã qua kiểm tra cấu trúc">
            {incoming.data.students.length} sinh viên, {incoming.data.courses.length} môn,{' '}
            {incoming.data.attendance.length} lượt điểm danh.{' '}
            <Button
              variant="secondary"
              onClick={() => setConfirm({ kind: 'restore', backup: incoming })}
            >
              Tiếp tục khôi phục
            </Button>
          </Notice>
        )}
      </section>
      {confirm && (
        <Confirm
          title={
            confirm.kind === 'restore'
              ? 'Thay thế dữ liệu hiện tại?'
              : confirm.kind === 'deleteAll'
                ? 'Xóa tất cả bản sao lưu trong phiên?'
                : confirm.kind === 'delete'
                  ? 'Xóa bản sao lưu trong phiên?'
                  : 'Tạo bản sao lưu demo?'
          }
          description={
            confirm.kind === 'restore'
              ? 'Dữ liệu hiện tại sẽ được thay bằng file đã chọn. Hãy tải bản sao lưu hiện tại trước. Sau khi khôi phục, cần đăng nhập bằng tài khoản trong bản sao lưu.'
              : confirm.kind === 'create'
                ? 'Tạo bản chụp dữ liệu trong bộ nhớ. Tải file sau khi tạo để giữ bản sao lưu.'
                : 'Thao tác này không xóa file JSON bạn đã tải về.'
          }
          requirePassword={confirm.kind !== 'delete'}
          danger={confirm.kind !== 'create'}
          onClose={() => setConfirm(null)}
          onConfirm={() => {
            if (confirm.kind === 'create')
              setBackups(prev => [{ ...snapshot(), id: uid('BACKUP') }, ...prev].slice(0, 3))
            if (confirm.kind === 'deleteAll') setBackups([])
            if (confirm.kind === 'delete')
              setBackups(prev => prev.filter(b => b.id !== confirm.backup.id))
            if (confirm.kind === 'restore') {
              persist(validateBackup(confirm.backup))
              logout()
            }
          }}
        />
      )}
    </>
  )
}

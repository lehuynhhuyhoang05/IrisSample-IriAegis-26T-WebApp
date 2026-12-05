import { createElement } from 'react'
import { ArrowCounterClockwise } from '@phosphor-icons/react/ArrowCounterClockwise'
import { ArrowLeft as PhArrowLeft } from '@phosphor-icons/react/ArrowLeft'
import { ArrowRight as PhArrowRight } from '@phosphor-icons/react/ArrowRight'
import { ArrowUpRight as PhArrowUpRight } from '@phosphor-icons/react/ArrowUpRight'
import { ArrowsClockwise } from '@phosphor-icons/react/ArrowsClockwise'
import { Books } from '@phosphor-icons/react/Books'
import { CalendarBlank } from '@phosphor-icons/react/CalendarBlank'
import { Camera as PhCamera } from '@phosphor-icons/react/Camera'
import { CameraSlash } from '@phosphor-icons/react/CameraSlash'
import { CaretRight } from '@phosphor-icons/react/CaretRight'
import { ChalkboardTeacher } from '@phosphor-icons/react/ChalkboardTeacher'
import { ChartBar } from '@phosphor-icons/react/ChartBar'
import { Check as PhCheck } from '@phosphor-icons/react/Check'
import { CheckCircle } from '@phosphor-icons/react/CheckCircle'
import { CircleNotch } from '@phosphor-icons/react/CircleNotch'
import { DownloadSimple } from '@phosphor-icons/react/DownloadSimple'
import { EnvelopeSimple } from '@phosphor-icons/react/EnvelopeSimple'
import { FloppyDisk } from '@phosphor-icons/react/FloppyDisk'
import { HardDrives } from '@phosphor-icons/react/HardDrives'
import { IdentificationCard } from '@phosphor-icons/react/IdentificationCard'
import { Info as PhInfo } from '@phosphor-icons/react/Info'
import { List } from '@phosphor-icons/react/List'
import { MagnifyingGlass } from '@phosphor-icons/react/MagnifyingGlass'
import { PaperPlaneTilt } from '@phosphor-icons/react/PaperPlaneTilt'
import { PencilSimple } from '@phosphor-icons/react/PencilSimple'
import { PlugsConnected } from '@phosphor-icons/react/PlugsConnected'
import { Plus as PhPlus } from '@phosphor-icons/react/Plus'
import { ShieldCheck as PhShieldCheck } from '@phosphor-icons/react/ShieldCheck'
import { SignOut } from '@phosphor-icons/react/SignOut'
import { Stack } from '@phosphor-icons/react/Stack'
import { Swatches } from '@phosphor-icons/react/Swatches'
import { Trash } from '@phosphor-icons/react/Trash'
import { UploadSimple } from '@phosphor-icons/react/UploadSimple'
import { UserCheck as PhUserCheck } from '@phosphor-icons/react/UserCheck'
import { UserCircle as PhUserCircle } from '@phosphor-icons/react/UserCircle'
import { UserFocus } from '@phosphor-icons/react/UserFocus'
import { Warning } from '@phosphor-icons/react/Warning'
import { X as PhX } from '@phosphor-icons/react/X'

// Optical duotone & filled glyphs tailored to IriAegis biometrics & classroom workflows.
// Direct per-icon imports keep Vite dev reloads and production builds fast (~38 modules, not 4700+).
function wrap(Component, name, defaultWeight = 'duotone') {
  function Icon({ size = 18, weight, ...props }) {
    const resolvedWeight =
      weight === 'fill' ? 'fill' : weight === 'regular' ? defaultWeight : weight || defaultWeight
    return createElement(Component, {
      size,
      weight: resolvedWeight,
      'aria-hidden': props['aria-label'] ? undefined : true,
      focusable: false,
      'data-icon': name,
      ...props,
    })
  }
  Icon.displayName = name
  return Icon
}

export const ArrowRight = wrap(PhArrowRight, 'ArrowRight', 'regular')
export const ArrowLeft = wrap(PhArrowLeft, 'ArrowLeft', 'regular')
export const ArrowUpRight = wrap(PhArrowUpRight, 'ArrowUpRight', 'regular')
export const ChevronRight = wrap(CaretRight, 'ChevronRight', 'bold')
export const BookOpen = wrap(Books, 'BookOpen')
export const CalendarCheck = wrap(UserFocus, 'CalendarCheck')
export const CalendarDays = wrap(CalendarBlank, 'CalendarDays')
export const ClipboardList = wrap(ChartBar, 'ClipboardList')
export const Database = wrap(HardDrives, 'Database')
export const Home = wrap(ChalkboardTeacher, 'Home')
export const LogOut = wrap(SignOut, 'LogOut', 'regular')
export const Mail = wrap(EnvelopeSimple, 'Mail')
export const Settings2 = wrap(PlugsConnected, 'Settings2')
export const ShieldCheck = wrap(PhShieldCheck, 'ShieldCheck')
export const UserCircle = wrap(PhUserCircle, 'UserCircle')
export const Users = wrap(IdentificationCard, 'Users')
export const UserCheck = wrap(PhUserCheck, 'UserCheck')
export const MoreHorizontal = wrap(List, 'MoreHorizontal', 'bold')
export const Camera = wrap(PhCamera, 'Camera')
export const CameraOff = wrap(CameraSlash, 'CameraOff')
export const Check = wrap(PhCheck, 'Check', 'bold')
export const RefreshCcw = wrap(ArrowsClockwise, 'RefreshCcw', 'regular')
export const RotateCcw = wrap(ArrowCounterClockwise, 'RotateCcw', 'regular')
export const X = wrap(PhX, 'X', 'bold')
export const Download = wrap(DownloadSimple, 'Download', 'regular')
export const FileUp = wrap(UploadSimple, 'FileUp', 'regular')
export const Edit2 = wrap(PencilSimple, 'Edit2')
export const Pencil = Edit2
export const Plus = wrap(PhPlus, 'Plus', 'bold')
export const Search = wrap(MagnifyingGlass, 'Search', 'regular')
export const Trash2 = wrap(Trash, 'Trash2')
export const Save = wrap(FloppyDisk, 'Save')
export const Send = wrap(PaperPlaneTilt, 'Send')
export const AlertCircle = wrap(Warning, 'AlertCircle')
export const CheckCircle2 = wrap(CheckCircle, 'CheckCircle2', 'fill')
export const Info = wrap(PhInfo, 'Info')
export const LoaderCircle = wrap(CircleNotch, 'LoaderCircle', 'bold')
export const Layers = wrap(Stack, 'Layers')
export const Palette = wrap(Swatches, 'Palette')

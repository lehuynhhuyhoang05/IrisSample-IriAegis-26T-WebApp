import { createElement } from 'react'
import {
  AlertCircle as LucideAlertCircle,
  ArrowLeft as LucideArrowLeft,
  ArrowRight as LucideArrowRight,
  ArrowUpRight as LucideArrowUpRight,
  BarChart3 as LucideBarChart3,
  BookOpen as LucideBookOpen,
  CalendarCheck2 as LucideCalendarCheck2,
  CalendarDays as LucideCalendarDays,
  Camera as LucideCamera,
  CameraOff as LucideCameraOff,
  Check as LucideCheck,
  CheckCircle2 as LucideCheckCircle2,
  ChevronRight as LucideChevronRight,
  Database as LucideDatabase,
  Download as LucideDownload,
  FileUp as LucideFileUp,
  Info as LucideInfo,
  Layers as LucideLayers,
  LayoutGrid as LucideLayoutGrid,
  LoaderCircle as LucideLoaderCircle,
  LogOut as LucideLogOut,
  Mail as LucideMail,
  Menu as LucideMenu,
  Palette as LucidePalette,
  Pencil as LucidePencil,
  Plus as LucidePlus,
  RefreshCcw as LucideRefreshCcw,
  RotateCcw as LucideRotateCcw,
  Save as LucideSave,
  Search as LucideSearch,
  Send as LucideSend,
  ShieldCheck as LucideShieldCheck,
  SlidersHorizontal as LucideSlidersHorizontal,
  Trash2 as LucideTrash2,
  UserCheck as LucideUserCheck,
  UserCircle2 as LucideUserCircle2,
  Users as LucideUsers,
  X as LucideX,
} from 'lucide-react'

function wrapIcon(Component, name) {
  function Icon({ size = 18, weight = 'regular', strokeWidth, ...props }) {
    return createElement(Component, {
      size,
      strokeWidth: strokeWidth || (weight === 'fill' ? 2.1 : 1.75),
      'aria-hidden': props['aria-label'] ? undefined : true,
      focusable: false,
      'data-icon': name,
      ...props,
    })
  }
  Icon.displayName = name
  return Icon
}

export const ArrowRight = wrapIcon(LucideArrowRight, 'ArrowRight'),
  ArrowLeft = wrapIcon(LucideArrowLeft, 'ArrowLeft'),
  ArrowUpRight = wrapIcon(LucideArrowUpRight, 'ArrowUpRight'),
  ChevronRight = wrapIcon(LucideChevronRight, 'ChevronRight')
export const BookOpen = wrapIcon(LucideBookOpen, 'BookOpen'),
  CalendarCheck = wrapIcon(LucideCalendarCheck2, 'CalendarCheck'),
  CalendarDays = wrapIcon(LucideCalendarDays, 'CalendarDays'),
  ClipboardList = wrapIcon(LucideBarChart3, 'ClipboardList')
export const Database = wrapIcon(LucideDatabase, 'Database'),
  Home = wrapIcon(LucideLayoutGrid, 'Home'),
  LogOut = wrapIcon(LucideLogOut, 'LogOut'),
  Mail = wrapIcon(LucideMail, 'Mail'),
  Settings2 = wrapIcon(LucideSlidersHorizontal, 'Settings2')
export const ShieldCheck = wrapIcon(LucideShieldCheck, 'ShieldCheck'),
  UserCircle = wrapIcon(LucideUserCircle2, 'UserCircle'),
  Users = wrapIcon(LucideUsers, 'Users'),
  UserCheck = wrapIcon(LucideUserCheck, 'UserCheck'),
  MoreHorizontal = wrapIcon(LucideMenu, 'MoreHorizontal')
export const Camera = wrapIcon(LucideCamera, 'Camera'),
  CameraOff = wrapIcon(LucideCameraOff, 'CameraOff'),
  Check = wrapIcon(LucideCheck, 'Check'),
  RefreshCcw = wrapIcon(LucideRefreshCcw, 'RefreshCcw'),
  RotateCcw = wrapIcon(LucideRotateCcw, 'RotateCcw'),
  X = wrapIcon(LucideX, 'X')
export const Download = wrapIcon(LucideDownload, 'Download'),
  FileUp = wrapIcon(LucideFileUp, 'FileUp'),
  Edit2 = wrapIcon(LucidePencil, 'Edit2'),
  Pencil = Edit2,
  Plus = wrapIcon(LucidePlus, 'Plus'),
  Search = wrapIcon(LucideSearch, 'Search'),
  Trash2 = wrapIcon(LucideTrash2, 'Trash2')
export const Save = wrapIcon(LucideSave, 'Save'),
  Send = wrapIcon(LucideSend, 'Send'),
  AlertCircle = wrapIcon(LucideAlertCircle, 'AlertCircle'),
  CheckCircle2 = wrapIcon(LucideCheckCircle2, 'CheckCircle2'),
  Info = wrapIcon(LucideInfo, 'Info'),
  LoaderCircle = wrapIcon(LucideLoaderCircle, 'LoaderCircle'),
  Layers = wrapIcon(LucideLayers, 'Layers'),
  Palette = wrapIcon(LucidePalette, 'Palette')

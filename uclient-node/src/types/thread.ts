import type {
  Status,
  UThreadAccessMode,
  UThreadAttachmentAccess,
  UThreadKind,
  UThreadSectionAccessMode,
} from "./enums.js";

export interface UThreadAiteUserData {
  id: number | null;
  uuid: string | null;
  nickname: string | null;
  username: string | null;
  avatar: string | null;
}

export interface UThreadAttachmentData {
  id: number;
  filename: string;
  originalFilename: string | null;
  mimeType: string | null;
  size: number | null;
  url: string | null;
}

export interface UThreadData {
  id: number;
  uuid: string;
  websiteId: number;
  sectionUuid: string | null;
  sectionName: string | null;
  title: string;
  content: string;
  aiteList: UThreadAiteUserData[];
  authorAccessId: string | null;
  authorName: string | null;
  authorAvatar: string | null;
  messageCount: number | null;
  lastMessageTime: string | null;
  pinned: boolean | null;
  locked: boolean | null;
  kind: UThreadKind;
  memberAccessIds: string[];
  accessMode: UThreadAccessMode;
  allowedAccessIds: string | null;
  status: Status;
  createdTime: string;
  updatedTime: string;
}

export interface UThreadPage {
  threadList: UThreadData[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface UThreadSectionData {
  id: number;
  uuid: string;
  websiteId: number;
  name: string;
  sortOrder: number | null;
  accessMode: UThreadSectionAccessMode;
  managerList: UThreadAiteUserData[];
  knownList: UThreadAiteUserData[];
  status: Status;
  createdTime: string;
  updatedTime: string;
}

export interface UThreadSectionPage {
  sectionList: UThreadSectionData[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface UThreadMessageData {
  id: number;
  uuid: string;
  websiteId: number;
  threadUuid: string;
  content: string;
  agentUuid: string | null;
  files: UThreadAttachmentData[];
  images: UThreadAttachmentData[];
  aiteList: UThreadAiteUserData[];
  authorAccessId: string | null;
  authorName: string | null;
  authorAvatar: string | null;
  likeCount: number;
  likedByViewer: boolean;
  status: Status;
  createdTime: string;
  updatedTime: string;
}

export interface UThreadMessagePage {
  messageList: UThreadMessageData[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface UThreadMessageSlice {
  messageList: UThreadMessageData[];
  nextBefore: string | null;
}

export interface UThreadMessageLikeState {
  likeCount: number;
  liked: boolean;
}

export interface UThreadInboxData {
  threadUuid: string;
  title: string;
  memberAccessIds: string[];
  lastMessagePreview: string | null;
  lastMessageAuthorAccessId: string | null;
  lastMessageTime: string | null;
  unreadCount: number;
  locked: boolean;
}

export interface UThreadSubscription {
  url: string;
  expiresAt: string;
  websiteId: number;
  threadUuid: string | null;
  userAccessId: string;
  agentUuid: string;
  cursor: number;
}

export interface UThreadEvent {
  cursor: number;
  type: string;
  threadUuid: string;
  messageUuid: string | null;
  actorAccessId: string | null;
  actorAgentUuid: string | null;
  createdTime: string;
}

export interface CreateUThread {
  status?: Status;
  attachmentAccess?: UThreadAttachmentAccess;
  title: string;
  content: string;
  sectionUuid?: string | null;
  accessId?: string | null;
  idempotencyKey?: string | null;
  aiteUserIds?: number[];
  aiteAccessIds?: string[];
  aiteUserUuids?: string[];
}

export interface CreateDirectUThread {
  title: string;
  content: string;
  creatorAccessId: string;
  memberAccessIds: string[];
  idempotencyKey: string;
}

export interface CreateUThreadMessage {
  notificationChannel?: string | null;
  content?: string | null;
  accessId?: string | null;
  agentUuid?: string | null;
  idempotencyKey?: string | null;
  fileIds?: number[];
  imageIds?: number[];
  aiteUserIds?: number[];
}

export interface CreateUThreadSection {
  name: string;
  sortOrder?: number | null;
  accessMode?: UThreadSectionAccessMode | null;
  managerUserIds?: number[];
  managerAccessIds?: string[];
  managerUserUuids?: string[];
  knownUserIds?: number[];
  knownAccessIds?: string[];
  knownUserUuids?: string[];
}

export interface UpdateUThread {
  title?: string | null;
  content?: string | null;
  sectionUuid?: string | null;
  clearSection?: boolean | null;
  pinned?: boolean | null;
  locked?: boolean | null;
  accessMode?: UThreadAccessMode | null;
  allowedAccessIds?: string | null;
  status?: Status | null;
}

export interface UpdateUThreadSection {
  name?: string | null;
  sortOrder?: number | null;
  status?: Status | null;
  accessMode?: UThreadSectionAccessMode | null;
  managerUserIds?: number[] | null;
  managerAccessIds?: string[] | null;
  managerUserUuids?: string[] | null;
  knownUserIds?: number[] | null;
  knownAccessIds?: string[] | null;
  knownUserUuids?: string[] | null;
}

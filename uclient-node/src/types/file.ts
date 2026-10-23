export interface UserverFileUpload {
  mimeType?: string | null;
  originalFilename?: string | null;
  size?: number | null;
}

export interface GenerateFileUploadUrl {
  accessId?: string | null;
  mimeType?: string | null;
  originalFilename?: string | null;
  size?: number | null;
}

export interface DeleteFile {
  fileId: number;
  downloadUrl: string;
}

export interface ResolveUserverFiles {
  accessId: string;
  fileIds: number[];
}

export interface UserverUploadFileUrl {
  id: number;
  filename: string;
  originalFilename: string;
  size: number | null;
  uploadUrl: string;
  downloadUrl: string;
}

export interface UserverFileData {
  id: number;
  filename: string;
  originalFilename: string | null;
  mimeType: string | null;
  size: number | null;
  url: string | null;
}

export type OffsetDateTime = string;
export type BigDecimal = number;

export type ResponseAttachmentType = "ACCESS_TOKEN" | "EVENT";

export interface ResponseAttachment {
  type: ResponseAttachmentType;
  value: string;
}

export interface IResponse<T> {
  code: string;
  msg: string;
  data: T;
  isf: boolean;
  att: ResponseAttachment[];
}

export interface Result<T> {
  code: string;
  msg: string;
  data: T | null;
  isf: boolean;
}

export const WEB_SUCCESS_CODE = "1";

export function success<T>(data: T): Result<T> {
  return { code: WEB_SUCCESS_CODE, msg: "no error", data, isf: false };
}

export function failure<T>(code: string, msg: string): Result<T> {
  return { code, msg, data: null, isf: true };
}

export function toResult<T>(response: IResponse<T>, operation: string): Result<T> {
  if (response.isf) {
    return failure(response.code, operation + "失败：" + response.msg);
  }
  return success(response.data);
}

export function requireData<T>(response: IResponse<T>, operation: string): Result<T> {
  const result = toResult(response, operation);
  if (result.isf) {
    return result;
  }
  if (result.data === null || result.data === undefined) {
    return failure(WEB_SUCCESS_CODE, operation + "失败：响应数据为空");
  }
  return result;
}

export function dataOrElse<T>(response: IResponse<T>, operation: string, fallback: T): Result<T> {
  const result = toResult(response, operation);
  if (result.isf || result.data !== null) {
    return result;
  }
  return success(fallback);
}

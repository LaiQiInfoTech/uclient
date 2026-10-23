import { describe, expect, it } from "vitest";

import { dataOrElse, failure, requireData, success, toResult } from "../src/result.js";
import type { IResponse } from "../src/result.js";

function envelope<T>(data: T, isf = false, msg = "no error"): IResponse<T> {
  return { code: isf ? "-1" : "1", msg, data, isf, att: [] };
}

describe("result semantics", () => {
  it("turns a successful envelope into a result without data loss", () => {
    expect(toResult(envelope({ id: 1 }), "读取")).toEqual({ code: "1", msg: "no error", data: { id: 1 }, isf: false });
  });

  it("prefixes the operation on failure", () => {
    expect(toResult(envelope(null, true, "没有权限"), "读取主题")).toEqual({
      code: "-1",
      msg: "读取主题失败：没有权限",
      data: null,
      isf: true,
    });
  });

  it("requires data for successful envelopes", () => {
    expect(requireData(envelope(null), "获取用户信息")).toEqual({
      code: "1",
      msg: "获取用户信息失败：响应数据为空",
      data: null,
      isf: true,
    });
  });

  it("keeps null failures from requireData", () => {
    expect(requireData(envelope(null, true, "boom"), "读取")).toEqual({
      code: "-1",
      msg: "读取失败：boom",
      data: null,
      isf: true,
    });
  });

  it("applies the fallback only for successful empty envelopes", () => {
    expect(dataOrElse(envelope(null), "获取列表", [])).toEqual({
      code: "1",
      msg: "no error",
      data: [],
      isf: false,
    });
    expect(dataOrElse(envelope([1]), "获取列表", [])).toEqual({
      code: "1",
      msg: "no error",
      data: [1],
      isf: false,
    });
    expect(dataOrElse(envelope(null, true, "boom"), "获取列表", [])).toEqual({
      code: "-1",
      msg: "获取列表失败：boom",
      data: null,
      isf: true,
    });
  });

  it("builds plain results", () => {
    expect(success(null)).toEqual({ code: "1", msg: "no error", data: null, isf: false });
    expect(failure("E", "bad")).toEqual({ code: "E", msg: "bad", data: null, isf: true });
  });
});

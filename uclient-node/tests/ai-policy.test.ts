import {afterEach, expect, it} from "vitest";
import {Userver} from "../src/index.js";
import {startFakeUserver, sendJson} from "./support/server.js";
import type {FakeUserver} from "./support/server.js";
let server: FakeUserver | undefined;
afterEach(async()=>{await server?.close();server=undefined;});
it.each([null, {userId:42,dailyKeyLimit:2,monthlyKeyLimit:10}])("accepts successful optional policy %j",async(data)=>{
 server=await startFakeUserver((_,res)=>sendJson(res,{code:"1",msg:"ok",data,isf:false,att:[]}));
 const client=new Userver({baseUrl:server.origin,website:{id:7,uuid:"site",secret:"secret"}});
 const result=await client.ai.getPolicy(42);
 expect(result.isf).toBe(false);expect(result.data).toEqual(data);
 expect(server.requests[0]!.url.searchParams.get("userId")).toBe("42");
});
it("preserves policy authentication failure",async()=>{
 server=await startFakeUserver((_,res)=>sendJson(res,{code:"AUTH_FAILED",msg:"invalid site",data:null,isf:true,att:[]}));
 const client=new Userver({baseUrl:server.origin,website:{id:7,uuid:"site",secret:"secret"}});
 const result=await client.ai.getPolicy();
 expect(result.isf).toBe(true);expect(result.code).toBe("AUTH_FAILED");
});

export interface UserverAiLedger { uuid: string; amount: number; balanceBefore: number; balanceAfter: number; type: string; remark: string | null; createdTime: string; }
export interface UserverAiCredit { ownerType: string; balance: number; ledger: UserverAiLedger[]; }
export interface TransferAiCredit { userId: number; amount: number; remark?: string | null; }
export interface BatchTransferAiCredit { transfers: TransferAiCredit[]; remark?: string | null; }
export interface AiWebsitePolicy { userId: number | null; dailyKeyLimit: number; monthlyKeyLimit: number; }
export interface UserverAiCreditPlan { uuid: string; name: string; priceUPoint: number; basePoints: number; bonusPoints: number; status: string; }
export interface UserverAiCreditOrder { uuid: string; planUuid: string; planName: string; priceUPoint: number; points: number; status: string; payment: unknown; }

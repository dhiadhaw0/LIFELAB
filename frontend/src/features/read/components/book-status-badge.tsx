import { Badge } from "@/components/ui/badge";
import { STATUS_LABEL, type BookStatus } from "../types";

const STYLE: Record<BookStatus, string> = {
  PLANNED: "bg-sand text-muted-foreground",
  READING: "bg-terracotta/15 text-terracotta-ink",
  COMPLETED: "bg-secondary text-secondary-foreground",
};

export function BookStatusBadge({ status }: { status: BookStatus }) {
  return <Badge className={`${STYLE[status]} border-0`}>{STATUS_LABEL[status]}</Badge>;
}

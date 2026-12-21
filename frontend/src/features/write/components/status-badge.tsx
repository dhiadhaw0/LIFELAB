import { Badge } from "@/components/ui/badge";
import { KIND_LABEL, STATUS_LABEL, type PostKind, type PostStatus } from "../types";

const STATUS_STYLE: Record<PostStatus, string> = {
  DRAFT: "bg-sand text-muted-foreground",
  PRIVATE: "bg-secondary text-secondary-foreground",
  PUBLISHED: "bg-terracotta/15 text-terracotta-ink",
};

export function StatusBadge({ status }: { status: PostStatus }) {
  return <Badge className={`${STATUS_STYLE[status]} border-0`}>{STATUS_LABEL[status]}</Badge>;
}

export function KindBadge({ kind }: { kind: PostKind }) {
  return (
    <Badge variant="outline" className="text-muted-foreground">
      {KIND_LABEL[kind]}
    </Badge>
  );
}

import { Avatar, AvatarFallback, AvatarImage } from "@/components/ui/avatar";

type Props = {
  name: string;
  src?: string;
  size?: "default" | "sm" | "lg";
  className?: string;
};

/** Profile picture with an initial as fallback while loading or when none is set. */
export function UserAvatar({ name, src, size, className }: Props) {
  return (
    <Avatar size={size} className={className}>
      {src && <AvatarImage src={src} alt="" />}
      <AvatarFallback className="bg-sand font-medium text-terracotta">
        {name.trim().charAt(0).toUpperCase() || "?"}
      </AvatarFallback>
    </Avatar>
  );
}

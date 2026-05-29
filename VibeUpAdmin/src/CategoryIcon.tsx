type CategoryIconProps = {
  name: string;
  size?: number;
  className?: string;
  title?: string;
};

export function CategoryIcon({ name, size = 24, className = "", title }: CategoryIconProps) {
  return (
    <span
      className={`material-symbols-rounded category-icon ${className}`.trim()}
      style={{ fontSize: size }}
      title={title ?? name}
      aria-hidden={title ? undefined : true}
      role={title ? "img" : undefined}
      aria-label={title}
    >
      {name}
    </span>
  );
}

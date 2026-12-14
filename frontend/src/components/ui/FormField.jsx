export function FormField({
  label,
  id,
  type = 'text',
  value,
  onChange,
  placeholder,
  required = true,
  maxLength,
  minLength,
  autoComplete,
}) {
  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={id} className="text-xs font-medium uppercase tracking-wider text-text-secondary">
        {label}
      </label>
      <input
        id={id}
        name={id}
        type={type}
        value={value}
        onChange={onChange}
        placeholder={placeholder}
        required={required}
        maxLength={maxLength}
        minLength={minLength}
        autoComplete={autoComplete}
        className="w-full rounded-lg bg-bg-elevated border border-border-subtle px-3.5 py-2.5 text-sm text-text-primary placeholder:text-text-secondary/50 focus:outline-none focus:border-gold-primary transition-colors"
      />
    </div>
  );
}
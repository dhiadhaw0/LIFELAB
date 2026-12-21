import ReactMarkdown, { type Components } from "react-markdown";
import remarkGfm from "remark-gfm";

/**
 * Renders user-written Markdown safely, including content written by other people.
 *  - no raw HTML (react-markdown escapes it; `rehype-raw` is deliberately not used)
 *  - javascript:/data: URLs are dropped by react-markdown's default URL transform
 *  - images are not rendered at all: a remote image would let an author track every reader
 *  - links open in a new tab with noopener/noreferrer and are marked as user-generated
 * Headings are shifted down one level because the page title is the <h1>.
 */
const components: Components = {
  h1: ({ children }) => <h2 dir="auto" className="mt-10 mb-4 font-heading text-3xl font-semibold">{children}</h2>,
  h2: ({ children }) => <h3 dir="auto" className="mt-8 mb-3 font-heading text-2xl font-semibold">{children}</h3>,
  h3: ({ children }) => <h4 dir="auto" className="mt-6 mb-2 font-heading text-xl font-semibold">{children}</h4>,
  h4: ({ children }) => <h5 dir="auto" className="mt-5 mb-2 text-lg font-semibold">{children}</h5>,
  h5: ({ children }) => <h6 dir="auto" className="mt-4 mb-2 font-semibold">{children}</h6>,
  h6: ({ children }) => <h6 dir="auto" className="mt-4 mb-2 font-semibold text-muted-foreground">{children}</h6>,
  p: ({ children }) => <p dir="auto" className="my-4 leading-8">{children}</p>,
  a: ({ href, children }) => (
    <a
      href={href}
      target="_blank"
      rel="noopener noreferrer nofollow ugc"
      className="font-medium text-terracotta underline underline-offset-4"
    >
      {children}
    </a>
  ),
  ul: ({ children }) => <ul dir="auto" className="my-4 list-disc space-y-1.5 ps-6">{children}</ul>,
  ol: ({ children }) => <ol dir="auto" className="my-4 list-decimal space-y-1.5 ps-6">{children}</ol>,
  blockquote: ({ children }) => (
    <blockquote dir="auto" className="my-6 border-s-4 border-terracotta/50 ps-5 font-heading text-lg text-muted-foreground italic">
      {children}
    </blockquote>
  ),
  pre: ({ children }) => (
    <pre className="my-5 overflow-x-auto rounded-2xl bg-sand p-4 text-sm leading-6">{children}</pre>
  ),
  code: ({ children, className }) => (
    <code className={className ?? "rounded bg-sand px-1.5 py-0.5 font-mono text-[0.9em]"}>{children}</code>
  ),
  hr: () => <hr className="my-10 border-border" />,
  table: ({ children }) => (
    <div className="my-6 overflow-x-auto">
      <table className="w-full border-collapse text-sm">{children}</table>
    </div>
  ),
  th: ({ children }) => <th className="border-b border-border px-3 py-2 text-start font-semibold">{children}</th>,
  td: ({ children }) => <td className="border-b border-border/60 px-3 py-2">{children}</td>,
};

export function Markdown({ children }: { children: string }) {
  return (
    <div className="text-lg text-foreground">
      <ReactMarkdown remarkPlugins={[remarkGfm]} disallowedElements={["img"]} components={components}>
        {children}
      </ReactMarkdown>
    </div>
  );
}

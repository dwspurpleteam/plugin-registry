import { useState } from "react";

export function validCoverUrl(value: string) {
  try {
    const url = new URL(value);
    return url.protocol === "https:" && !url.username && !url.password;
  } catch {
    return false;
  }
}

export function PluginCover({ id, url }: { id: string; url?: string | null }) {
  const [failed, setFailed] = useState<string>();
  const archive = "/assets/attendance-archive.png";
  if (id === "attendance" && !url && failed !== archive) {
    return (
      <a className="attendance-preview" href={archive} target="_blank" rel="noopener noreferrer"
        aria-label="Открыть скриншот архива посещаемости в новой вкладке">
        <img className="plugin-cover" alt="" src={archive} onError={() => setFailed(archive)} />
      </a>
    );
  }
  if (url && url !== failed && validCoverUrl(url)) {
    return (
      <img className="plugin-cover" alt="" src={url} loading="lazy"
        referrerPolicy="no-referrer" onError={() => setFailed(url)} />
    );
  }

  const attendance = id === "attendance";
  const quiz = id === "quiz";
  const ink = attendance ? "#147b69" : quiz ? "#b7512f" : "#6558d3";
  return (
    <svg className="plugin-cover" viewBox="0 0 320 128" aria-hidden="true"
      style={{ background: attendance ? "#daf5ec" : quiz ? "#ffead6" : "#eeebff" }}>
      <g fill={ink}>
        <circle cx="160" cy="64" r="60" opacity=".1" />
        <path d="M66 31l3 9 9 3-9 3-3 9-3-9-9-3 9-3zM252 72l2 7 7 2-7 2-2 7-2-7-7-2 7-2z"/>
        <circle cx="228" cy="31" r="4" />
        <circle cx="88" cy="94" r="3" />
      </g>
      <g stroke={ink} strokeWidth="3" strokeLinejoin="round" strokeLinecap="round" fill="white">
        {attendance ? (
          <g transform="rotate(-7 160 64)">
            <rect x="121" y="23" width="78" height="86" rx="10" />
            <rect x="144" y="17" width="32" height="13" rx="5" fill={ink} />
            {[46, 65, 84].map(y => (
              <g key={y} transform={`translate(135 ${y})`}>
                <circle r="4" fill={ink} />
                <path d="M13 0h35" opacity=".5" />
              </g>
            ))}
            <circle cx="196" cy="89" r="19" fill={ink} />
            <path d="M187 89l6 6 12-13" stroke="white" strokeWidth="4" />
          </g>
        ) : quiz ? (
          <>
            <rect x="145" y="29" width="64" height="75" rx="10" transform="rotate(12 177 66)" fill={ink} />
            <g transform="rotate(-10 145 60)">
              <rect x="111" y="20" width="70" height="82" rx="10" />
              <path d="M134 50a12 12 0 1 1 18 10q-6 3-6 9" fill="none" strokeWidth="6" />
              <circle cx="146" cy="81" r="2" fill={ink} />
            </g>
          </>
        ) : (
          <g transform="rotate(-9 160 64)">
            <path d="M123 36h27a12 12 0 1 1 22 0h25v25a12 12 0 1 1 0 22v20h-74V79a12 12 0 1 0 0-22z" />
            <path d="M151 70h20m-10-10v20" strokeWidth="5" />
          </g>
        )}
      </g>
    </svg>
  );
}

import { useEffect, useState } from "react";
import { LuSearch } from "react-icons/lu";

/** Reports what was typed once the user pauses */
const SearchField = ({ value, onSearch, label }) => {
  const [text, setText] = useState(value);

  useEffect(() => {
    if (text.trim() === value) return undefined;
    const timer = setTimeout(() => onSearch(text.trim()), 300);
    return () => clearTimeout(timer);
  }, [text, value, onSearch]);

  return (
    <div className="search">
      <LuSearch aria-hidden="true" />
      <input type="search" aria-label={label} placeholder={label} value={text} onChange={(e) => setText(e.target.value)} />
    </div>
  );
};

export default SearchField;

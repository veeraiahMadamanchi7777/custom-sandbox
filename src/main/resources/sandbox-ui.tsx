import { useState } from 'react';
import { Save, Plus, Trash2, ChevronDown, ChevronUp, CheckCircle, Circle, X } from 'lucide-react';

export default function APIMockBuilder() {
  const [endpoints, setEndpoints] = useState({});
  const [activeEndpoint, setActiveEndpoint] = useState(null);
  const [step, setStep] = useState('endpoints');
  const [newEndpoint, setNewEndpoint] = useState({
    method: 'GET',
    path: '',
    input: {},
    primary: { format: '' },
    rules: { type: '', scenarios: [] }
  });
  const [currentInput, setCurrentInput] = useState({
    name: '',
    from: 'path',
    paths: ['']
  });
  const [currentRule, setCurrentRule] = useState({
    name: '',
    find: { match: [] },
    responseTemplate: {},
    status: 200
  });
  const [currentMatch, setCurrentMatch] = useState({
    field: '',
    operator: 'equals',
    value: ''
  });
  const [currentValidation, setCurrentValidation] = useState({
    required: [],
    pattern: {},
    enum: {}
  });
  const [jsonOutput, setJsonOutput] = useState('');
  const [showOutput, setShowOutput] = useState(false);

  const handleAddEndpoint = () => {
    if (!newEndpoint.path) return;

    const endpointKey = `${newEndpoint.method}-${newEndpoint.path}`;
    setEndpoints({
      ...endpoints,
      [endpointKey]: {
        input: newEndpoint.input,
        primary: newEndpoint.primary,
        rules: newEndpoint.rules
      }
    });
    setActiveEndpoint(endpointKey);
    setStep('inputs');
  };

  const handleAddInput = () => {
    if (!currentInput.name) return;

    const endpointKey = activeEndpoint;
    const updatedEndpoints = {...endpoints};

    updatedEndpoints[endpointKey].input = {
      ...updatedEndpoints[endpointKey].input,
      [currentInput.name]: {
        from: [currentInput.from],
        paths: currentInput.paths
      }
    };

    setEndpoints(updatedEndpoints);
    setCurrentInput({
      name: '',
      from: 'path',
      paths: ['']
    });
  };

  const handleAddRule = () => {
    if (!currentRule.name) return;

    const endpointKey = activeEndpoint;
    const updatedEndpoints = {...endpoints};

    if (!updatedEndpoints[endpointKey].rules.scenarios) {
      updatedEndpoints[endpointKey].rules.scenarios = [];
    }

    updatedEndpoints[endpointKey].rules.scenarios.push({
      name: currentRule.name,
      find: currentRule.find,
      responseTemplate: currentRule.responseTemplate,
      status: currentRule.status
    });

    setEndpoints(updatedEndpoints);
    setCurrentRule({
      name: '',
      find: { match: [] },
      responseTemplate: {},
      status: 200
    });
  };

  const handleAddMatch = () => {
    if (!currentMatch.field) return;

    const updatedRule = {...currentRule};
    updatedRule.find.match.push({...currentMatch});

    setCurrentRule(updatedRule);
    setCurrentMatch({
      field: '',
      operator: 'equals',
      value: ''
    });
  };

  const handleSetRuleType = (type) => {
    const endpointKey = activeEndpoint;
    const updatedEndpoints = {...endpoints};

    updatedEndpoints[endpointKey].rules.type = type;

    setEndpoints(updatedEndpoints);
  };

  const handleUpdatePrimaryFormat = (format) => {
    const endpointKey = activeEndpoint;
    const updatedEndpoints = {...endpoints};

    updatedEndpoints[endpointKey].primary.format = format;

    setEndpoints(updatedEndpoints);
  };

  const handleAddRequiredField = (field) => {
    if (!currentValidation.required.includes(field)) {
      setCurrentValidation({
        ...currentValidation,
        required: [...currentValidation.required, field]
      });
    }
  };

  const handleRemoveRequiredField = (field) => {
    setCurrentValidation({
      ...currentValidation,
      required: currentValidation.required.filter(f => f !== field)
    });
  };

  const handleAddPattern = (field, pattern) => {
    setCurrentValidation({
      ...currentValidation,
      pattern: {
        ...currentValidation.pattern,
        [field]: pattern
      }
    });
  };

  const handleAddEnum = (field, values) => {
    setCurrentValidation({
      ...currentValidation,
      enum: {
        ...currentValidation.enum,
        [field]: values.split(',').map(v => v.trim())
      }
    });
  };

  const handleSaveValidation = () => {
    const endpointKey = activeEndpoint;
    const updatedEndpoints = {...endpoints};

    updatedEndpoints[endpointKey].validation = {...currentValidation};

    setEndpoints(updatedEndpoints);
  };

  const handleGenerateJSON = () => {
    const output = {
      endpoints: endpoints
    };

    setJsonOutput(JSON.stringify(output, null, 2));
    setShowOutput(true);
  };

  const renderEndpointForm = () => (
    <div className="space-y-4">
      <h2 className="text-xl font-semibold">Define Your API Endpoint</h2>

      <div className="flex items-center gap-2">
        <select
          className="p-2 border rounded w-24"
          value={newEndpoint.method}
          onChange={(e) => setNewEndpoint({...newEndpoint, method: e.target.value})}
        >
          <option value="GET">GET</option>
          <option value="POST">POST</option>
          <option value="PUT">PUT</option>
          <option value="DELETE">DELETE</option>
          <option value="PATCH">PATCH</option>
        </select>

        <input
          className="p-2 border rounded flex-1"
          placeholder="Path (e.g. /api/v1/customers/{id})"
          value={newEndpoint.path}
          onChange={(e) => setNewEndpoint({...newEndpoint, path: e.target.value})}
        />
      </div>

      <div className="flex justify-end">
        <button
          className="flex items-center gap-2 bg-blue-500 text-white px-4 py-2 rounded"
          onClick={handleAddEndpoint}
        >
          <Plus size={16} /> Continue to Inputs
        </button>
      </div>

      {Object.keys(endpoints).length > 0 && (
        <div className="mt-8">
          <h3 className="font-medium">Existing Endpoints:</h3>
          <ul className="mt-2 space-y-2">
            {Object.keys(endpoints).map(key => (
              <li
                key={key}
                className={`p-2 border rounded cursor-pointer ${activeEndpoint === key ? 'bg-blue-100 border-blue-400' : ''}`}
                onClick={() => {
                  setActiveEndpoint(key);
                  setStep('inputs');
                }}
              >
                {key}
              </li>
            ))}
          </ul>
        </div>
      )}
    </div>
  );

  const renderInputsForm = () => {
    const currentEndpointInputs = endpoints[activeEndpoint]?.input || {};

    return (
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-semibold">Define Inputs</h2>
          <div className="text-sm text-gray-500">{activeEndpoint}</div>
        </div>

        <div className="bg-gray-50 p-4 rounded border">
          <h3 className="font-medium mb-2">Add a new input parameter</h3>
          <div className="space-y-3">
            <div className="grid grid-cols-3 gap-3">
              <input
                className="p-2 border rounded"
                placeholder="Parameter name"
                value={currentInput.name}
                onChange={(e) => setCurrentInput({...currentInput, name: e.target.value})}
              />

              <select
                className="p-2 border rounded"
                value={currentInput.from}
                onChange={(e) => setCurrentInput({...currentInput, from: e.target.value})}
              >
                <option value="path">Path</option>
                <option value="query">Query</option>
                <option value="body">Body</option>
                <option value="header">Header</option>
              </select>

              <input
                className="p-2 border rounded"
                placeholder="JSON path (e.g. customer.name)"
                value={currentInput.paths[0]}
                onChange={(e) => setCurrentInput({...currentInput, paths: [e.target.value]})}
              />
            </div>

            <button
              className="flex items-center gap-2 bg-green-500 text-white px-3 py-1 rounded text-sm"
              onClick={handleAddInput}
            >
              <Plus size={16} /> Add Input
            </button>
          </div>
        </div>

        {Object.keys(currentEndpointInputs).length > 0 && (
          <div className="mt-4">
            <h3 className="font-medium">Current Inputs:</h3>
            <div className="mt-2 border rounded overflow-hidden">
              <table className="w-full text-sm">
                <thead className="bg-gray-100">
                  <tr>
                    <th className="p-2 text-left">Name</th>
                    <th className="p-2 text-left">From</th>
                    <th className="p-2 text-left">Paths</th>
                  </tr>
                </thead>
                <tbody>
                  {Object.keys(currentEndpointInputs).map(key => (
                    <tr key={key} className="border-t">
                      <td className="p-2">{key}</td>
                      <td className="p-2">{currentEndpointInputs[key].from.join(', ')}</td>
                      <td className="p-2">{currentEndpointInputs[key].paths.join(', ')}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}

        <div className="flex justify-between mt-6">
          <button
            className="flex items-center gap-2 bg-gray-300 px-4 py-2 rounded"
            onClick={() => setStep('endpoints')}
          >
            Back to Endpoints
          </button>

          <button
            className="flex items-center gap-2 bg-blue-500 text-white px-4 py-2 rounded"
            onClick={() => setStep('primary')}
          >
            Continue to Primary Key
          </button>
        </div>
      </div>
    );
  };

  const renderPrimaryKeyForm = () => (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h2 className="text-xl font-semibold">Define Primary Key Format</h2>
        <div className="text-sm text-gray-500">{activeEndpoint}</div>
      </div>

      <div className="bg-gray-50 p-4 rounded border">
        <p className="text-sm text-gray-600 mb-3">
          The primary key format determines how to identify resources. You can use input parameters with the $ prefix.
        </p>

        <input
          className="p-2 border rounded w-full"
          placeholder="e.g. $accountNumber:$routingNumber"
          value={endpoints[activeEndpoint]?.primary?.format || ''}
          onChange={(e) => handleUpdatePrimaryFormat(e.target.value)}
        />
      </div>

      <div className="flex justify-between mt-6">
        <button
          className="flex items-center gap-2 bg-gray-300 px-4 py-2 rounded"
          onClick={() => setStep('inputs')}
        >
          Back to Inputs
        </button>

        <button
          className="flex items-center gap-2 bg-blue-500 text-white px-4 py-2 rounded"
          onClick={() => setStep('rules')}
        >
          Continue to Rules
        </button>
      </div>
    </div>
  );

  const renderRulesForm = () => (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h2 className="text-xl font-semibold">Define Rules</h2>
        <div className="text-sm text-gray-500">{activeEndpoint}</div>
      </div>

      <div className="bg-gray-50 p-4 rounded border">
        <h3 className="font-medium mb-2">Rule Type</h3>
        <div className="flex gap-4">
          <button
            className={`px-3 py-1 rounded ${endpoints[activeEndpoint]?.rules?.type === 'read' ? 'bg-blue-500 text-white' : 'bg-gray-200'}`}
            onClick={() => handleSetRuleType('read')}
          >
            Read
          </button>
          <button
            className={`px-3 py-1 rounded ${endpoints[activeEndpoint]?.rules?.type === 'write' ? 'bg-blue-500 text-white' : 'bg-gray-200'}`}
            onClick={() => handleSetRuleType('write')}
          >
            Write
          </button>
        </div>
      </div>

      <div className="bg-gray-50 p-4 rounded border">
        <h3 className="font-medium mb-2">Add a new scenario</h3>
        <div className="space-y-3">
          <input
            className="p-2 border rounded w-full"
            placeholder="Scenario name (e.g. scenario:1)"
            value={currentRule.name}
            onChange={(e) => setCurrentRule({...currentRule, name: e.target.value})}
          />

          <div className="border p-3 rounded bg-white">
            <h4 className="font-medium mb-2">Match Conditions</h4>

            <div className="grid grid-cols-3 gap-2 mb-2">
              <select
                className="p-2 border rounded"
                value={currentMatch.field}
                onChange={(e) => setCurrentMatch({...currentMatch, field: e.target.value})}
              >
                <option value="">Select field</option>
                {Object.keys(endpoints[activeEndpoint]?.input || {}).map(key => (
                  <option key={key} value={key}>{key}</option>
                ))}
              </select>

              <select
                className="p-2 border rounded"
                value={currentMatch.operator}
                onChange={(e) => setCurrentMatch({...currentMatch, operator: e.target.value})}
              >
                <option value="equals">equals</option>
                <option value="contains">contains</option>
                <option value=">">greater than</option>
                <option value="<">less than</option>
              </select>

              <div className="flex">
                <input
                  className="p-2 border rounded flex-1"
                  placeholder="Value"
                  value={currentMatch.value}
                  onChange={(e) => setCurrentMatch({...currentMatch, value: e.target.value})}
                />
                <button
                  className="bg-green-500 text-white px-2 ml-1 rounded"
                  onClick={handleAddMatch}
                >
                  <Plus size={16} />
                </button>
              </div>
            </div>

            {currentRule.find.match.length > 0 && (
              <div className="mt-2 mb-4 border rounded overflow-hidden">
                <table className="w-full text-sm">
                  <thead className="bg-gray-100">
                    <tr>
                      <th className="p-2 text-left">Field</th>
                      <th className="p-2 text-left">Operator</th>
                      <th className="p-2 text-left">Value</th>
                    </tr>
                  </thead>
                  <tbody>
                    {currentRule.find.match.map((match, idx) => (
                      <tr key={idx} className="border-t">
                        <td className="p-2">{match.field}</td>
                        <td className="p-2">{match.operator}</td>
                        <td className="p-2">{match.value}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}

            <h4 className="font-medium mb-2">Response Template</h4>
            <textarea
              className="p-2 border rounded w-full h-32 font-mono text-sm"
              placeholder='{"accountNumber": "$accountNumber", "balance": "200", "name": "#faker:name.fullName"}'
              value={JSON.stringify(currentRule.responseTemplate, null, 2)}
              onChange={(e) => {
                try {
                  const parsed = JSON.parse(e.target.value);
                  setCurrentRule({...currentRule, responseTemplate: parsed});
                } catch (err) {
                  // Allow invalid JSON during typing
                }
              }}
            />

            <div className="mt-2">
              <label className="block text-sm font-medium mb-1">HTTP Status Code</label>
              <input
                type="number"
                className="p-2 border rounded w-24"
                value={currentRule.status}
                onChange={(e) => setCurrentRule({...currentRule, status: parseInt(e.target.value)})}
              />
            </div>
          </div>

          <button
            className="flex items-center gap-2 bg-green-500 text-white px-3 py-1 rounded"
            onClick={handleAddRule}
          >
            <Plus size={16} /> Add Scenario
          </button>
        </div>
      </div>

      {endpoints[activeEndpoint]?.rules?.scenarios?.length > 0 && (
        <div className="mt-4">
          <h3 className="font-medium">Current Scenarios:</h3>
          <div className="mt-2 space-y-2">
            {endpoints[activeEndpoint]?.rules?.scenarios.map((scenario, idx) => (
              <div key={idx} className="border rounded p-3">
                <h4 className="font-medium">{scenario.name}</h4>
                <div className="text-sm mt-2">
                  <div className="font-medium">Match Conditions:</div>
                  <ul className="ml-4 list-disc">
                    {scenario.find.match.map((match, mIdx) => (
                      <li key={mIdx}>
                        {match.field} {match.operator} {match.value}
                      </li>
                    ))}
                  </ul>
                </div>
                <div className="text-sm mt-2">
                  <div className="font-medium">Response Status: {scenario.status || 200}</div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      <div className="flex justify-between mt-6">
        <button
          className="flex items-center gap-2 bg-gray-300 px-4 py-2 rounded"
          onClick={() => setStep('primary')}
        >
          Back to Primary Key
        </button>

        <button
          className="flex items-center gap-2 bg-blue-500 text-white px-4 py-2 rounded"
          onClick={() => setStep('validation')}
        >
          Continue to Validation
        </button>
      </div>
    </div>
  );

  const renderValidationForm = () => {
    const inputFields = Object.keys(endpoints[activeEndpoint]?.input || {});

    return (
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-semibold">Define Validation Rules</h2>
          <div className="text-sm text-gray-500">{activeEndpoint}</div>
        </div>

        <div className="bg-gray-50 p-4 rounded border">
          <h3 className="font-medium mb-2">Required Fields</h3>
          <div className="flex flex-wrap gap-2 mb-4">
            {inputFields.map(field => (
              <button
                key={field}
                className={`px-3 py-1 rounded flex items-center gap-1 ${
                  currentValidation.required.includes(field)
                    ? 'bg-blue-500 text-white'
                    : 'bg-gray-200'
                }`}
                onClick={() =>
                  currentValidation.required.includes(field)
                    ? handleRemoveRequiredField(field)
                    : handleAddRequiredField(field)
                }
              >
                {currentValidation.required.includes(field) ? (
                  <CheckCircle size={16} />
                ) : (
                  <Circle size={16} />
                )}
                {field}
              </button>
            ))}
          </div>

          <h3 className="font-medium mb-2">Pattern Validation</h3>
          <div className="space-y-2 mb-4">
            {inputFields.map(field => (
              <div key={field} className="flex gap-2">
                <div className="w-1/3 p-2 bg-gray-100 rounded text-sm">{field}</div>
                <input
                  className="p-2 border rounded flex-1"
                  placeholder="Regex pattern"
                  value={currentValidation.pattern[field] || ''}
                  onChange={(e) => handleAddPattern(field, e.target.value)}
                />
              </div>
            ))}
          </div>

          <h3 className="font-medium mb-2">Enum Validation</h3>
          <div className="space-y-2">
            {inputFields.map(field => (
              <div key={field} className="flex gap-2">
                <div className="w-1/3 p-2 bg-gray-100 rounded text-sm">{field}</div>
                <input
                  className="p-2 border rounded flex-1"
                  placeholder="Comma separated values"
                  value={currentValidation.enum[field] ? currentValidation.enum[field].join(', ') : ''}
                  onChange={(e) => handleAddEnum(field, e.target.value)}
                />
              </div>
            ))}
          </div>

          <button
            className="flex items-center gap-2 bg-green-500 text-white px-3 py-1 rounded mt-4"
            onClick={handleSaveValidation}
          >
            <Save size={16} /> Save Validation Rules
          </button>
        </div>

        <div className="flex justify-between mt-6">
          <button
            className="flex items-center gap-2 bg-gray-300 px-4 py-2 rounded"
            onClick={() => setStep('rules')}
          >
            Back to Rules
          </button>

          <button
            className="flex items-center gap-2 bg-blue-500 text-white px-4 py-2 rounded"
            onClick={() => {
              handleGenerateJSON();
              setStep('output');
            }}
          >
            Generate JSON
          </button>
        </div>
      </div>
    );
  };

  const renderOutput = () => (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h2 className="text-xl font-semibold">Generated JSON Configuration</h2>
        <button
          className="flex items-center gap-2 bg-gray-300 px-2 py-1 rounded text-sm"
          onClick={() => setStep('endpoints')}
        >
          Back to Builder
        </button>
      </div>

      <div className="bg-gray-50 p-4 rounded border">
        <pre className="text-sm overflow-auto max-h-96 bg-gray-900 text-green-300 p-4 rounded">
          {jsonOutput}
        </pre>
      </div>
    </div>
  );

  return (
    <div className="max-w-4xl mx-auto p-4">
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold">API Mock Builder</h1>

        <div className="flex items-center gap-4">
          <div className="flex items-center">
            <div className={`h-2 w-2 rounded-full mr-2 ${
              step === 'endpoints' ? 'bg-blue-500' : 'bg-gray-300'
            }`}></div>
            <span className={step === 'endpoints' ? 'font-medium' : ''}>Endpoints</span>
          </div>

          <div className="flex items-center">
            <div className={`h-2 w-2 rounded-full mr-2 ${
              step === 'inputs' ? 'bg-blue-500' : 'bg-gray-300'
            }`}></div>
            <span className={step === 'inputs' ? 'font-medium' : ''}>Inputs</span>
          </div>

          <div className="flex items-center">
            <div className={`h-2 w-2 rounded-full mr-2 ${
              step === 'primary' ? 'bg-blue-500' : 'bg-gray-300'
            }`}></div>
            <span className={step === 'primary' ? 'font-medium' : ''}>Primary Key</span>
          </div>

          <div className="flex items-center">
            <div className={`h-2 w-2 rounded-full mr-2 ${
              step === 'rules' ? 'bg-blue-500' : 'bg-gray-300'
            }`}></div>
            <span className={step === 'rules' ? 'font-medium' : ''}>Rules</span>
          </div>

          <div className="flex items-center">
            <div className={`h-2 w-2 rounded-full mr-2 ${
              step === 'validation' ? 'bg-blue-500' : 'bg-gray-300'
            }`}></div>
            <span className={step === 'validation' ? 'font-medium' : ''}>Validation</span>
          </div>

          <div className="flex items-center">
            <div className={`h-2 w-2 rounded-full mr-2 ${
              step === 'output' ? 'bg-blue-500' : 'bg-gray-300'
            }`}></div>
            <span className={step === 'output' ? 'font-medium' : ''}>Output</span>
          </div>
        </div>
      </div>

      <div className="bg-white rounded border shadow p-6">
        {step === 'endpoints' && renderEndpointForm()}
        {step === 'inputs' && renderInputsForm()}
        {step === 'primary' && renderPrimaryKeyForm()}
        {step === 'rules' && renderRulesForm()}
        {step === 'validation' && renderValidationForm()}
        {step === 'output' && renderOutput()}
      </div>
    </div>
  );
}
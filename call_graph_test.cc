// Copyright 2011-2026 Google LLC
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     https://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

#include "third_party/zynamics/bindiff/call_graph.h"

#include <boost/graph/compressed_sparse_row_graph.hpp>  // NOLINT
#include <cstdint>
#include <limits>
#include <memory>
#include <string>
#include <utility>

#include "gmock/gmock.h"
#include "gtest/gtest.h"
#include "third_party/absl/status/status.h"
#include "third_party/absl/status/status_matchers.h"
#include "third_party/zynamics/bindiff/instruction.h"
#include "third_party/zynamics/bindiff/test_util.h"
#include "third_party/zynamics/binexport/binexport2.pb.h"
#include "third_party/zynamics/binexport/util/types.h"

namespace security::bindiff {
namespace {

using ::absl_testing::IsOk;
using ::absl_testing::StatusIs;
using ::testing::DoubleNear;
using ::testing::Eq;
using ::testing::HasSubstr;
using ::testing::IsEmpty;
using ::testing::IsTrue;
using ::testing::Ne;
using ::testing::StrEq;

TEST(EmptyCallGraphTest, Construction) {
  CallGraph call_graph;  // Empty

  // Verify metadata
  EXPECT_THAT(call_graph.GetFilename(), IsEmpty());
  EXPECT_THAT(call_graph.GetFilePath(), IsEmpty());
  EXPECT_THAT(call_graph.GetExeFilename(), IsEmpty());
  EXPECT_THAT(call_graph.GetExeHash(), IsEmpty());

  // No vertices, no edges
  EXPECT_THAT(boost::num_vertices(call_graph.GetGraph()), Eq(0));
  EXPECT_THAT(boost::num_edges(call_graph.GetGraph()), Eq(0));
  EXPECT_THAT(call_graph.GetVertex(0), Eq(CallGraph::kInvalidVertex));
  EXPECT_THAT(call_graph.GetVertex(std::numeric_limits<Address>::max()),
              Eq(CallGraph::kInvalidVertex));

  // Empty graph's MD index should be exactly zero
  call_graph.CalculateTopology();
  EXPECT_THAT(call_graph.GetMdIndex(), Eq(0.0));

  call_graph.SetMdIndex(47.0);
  EXPECT_THAT(call_graph.GetMdIndex(), Eq(47.0));

  EXPECT_THAT(call_graph.comments(), IsEmpty());
}

TEST(EmptyCallGraphDeathTest, QueryingVerticesCrashes) {
  CallGraph call_graph;  // Empty

  // These should fail in all builds.
  EXPECT_DEATH_IF_SUPPORTED(call_graph.GetAddress(CallGraph::kInvalidVertex),
                            "");
  EXPECT_DEATH_IF_SUPPORTED(call_graph.GetMdIndex(CallGraph::kInvalidVertex),
                            "");
  EXPECT_DEATH_IF_SUPPORTED(
      call_graph.GetMdIndexInverted(CallGraph::kInvalidVertex), "");
}

TEST(EmptyCallGraphTest, CrossPlatformFileBasenames) {
  CallGraph call_graph;  // Empty
  CallGraphPeer call_graph_peer(call_graph);

  // Plain filename
  call_graph_peer.set_filename("primary.v1.test.exe");
  EXPECT_THAT(call_graph.GetFilename(), StrEq("primary.v1.test"));

  // Windows style
  call_graph_peer.set_filename(R"(C:\TEMP\RE.project\primary.v1.test.exe)");
  EXPECT_THAT(call_graph.GetFilename(), StrEq("primary.v1.test"));

  // Posix style
  call_graph_peer.set_filename(R"(/tmp/RE.project/primary.v1.test.exe)");
  EXPECT_THAT(call_graph.GetFilename(), StrEq("primary.v1.test"));
}

class SimpleCallGraphTest : public ::testing::Test {
 protected:
  SimpleCallGraphTest()
      : binary_(DiffBinaryBuilder()
                    .AddFunctions(
                        {FunctionBuilder(0x10000, "func_a")
                             .AddBasicBlocks(
                                 {BasicBlockBuilder("entry")
                                      .AddInstructions(
                                          {InstructionBuilder("test eax, eax"),
                                           InstructionBuilder("jz loc_10002")})
                                      .SetFlowTrue("loc_10002")
                                      .SetFlowFalse("loc_10004"),
                                  BasicBlockBuilder("loc_10002")
                                      .AddInstructions(
                                          {InstructionBuilder("mov eax, 1"),
                                           InstructionBuilder("jmp loc_10005")})
                                      .SetFlow("loc_10005"),
                                  BasicBlockBuilder("loc_10004")
                                      .AddInstructions(
                                          {InstructionBuilder("xor eax, eax")})
                                      .SetFlow("loc_10005"),
                                  BasicBlockBuilder("loc_10005")
                                      .AddInstructions(
                                          {InstructionBuilder("ret")})}),
                         FunctionBuilder(0x20000, "func_b")
                             .AddBasicBlocks(
                                 {BasicBlockBuilder("entry").AddInstructions(
                                     {InstructionBuilder("call func_a")
                                          .SetCallsFunction("func_a"),
                                      InstructionBuilder("ret")})})})
                    .Build(cache_)),
        call_graph_(binary_->call_graph) {}

  Instruction::Cache cache_;
  std::unique_ptr<DiffBinary> binary_;
  CallGraph& call_graph_;  // Convenient access to binary_.call_graph
};

TEST_F(SimpleCallGraphTest, Construction) {
  EXPECT_THAT(boost::num_vertices(call_graph_.GetGraph()), Eq(2));
  EXPECT_THAT(boost::num_edges(call_graph_.GetGraph()), Eq(1));
}

TEST_F(SimpleCallGraphTest, TopologyValid) {
  call_graph_.CalculateTopology();
  EXPECT_THAT(call_graph_.GetMdIndex(), DoubleNear(0.132036, 0.000001));

  const auto func_a = call_graph_.GetVertex(0x10000);
  ASSERT_THAT(func_a, Ne(CallGraph::kInvalidVertex));

  const auto func_b = call_graph_.GetVertex(0x20000);
  ASSERT_THAT(func_b, Ne(CallGraph::kInvalidVertex));

  EXPECT_THAT(call_graph_.FindEdge(func_b, func_a).second, IsTrue());
}

BinExport2 MakeValidCallGraphProto() {
  BinExport2 proto;
  proto.mutable_meta_information()->set_executable_name("test");
  auto* cg = proto.mutable_call_graph();
  cg->add_vertex()->set_address(0x1000);
  cg->add_vertex()->set_address(0x2000);
  auto* edge = cg->add_edge();
  edge->set_source_vertex_index(1);
  edge->set_target_vertex_index(0);
  return proto;
}

TEST(CallGraphReadTest, ValidProto) {
  CallGraph call_graph;
  ASSERT_THAT(call_graph.Read(MakeValidCallGraphProto(), "test.BinExport"),
              IsOk());

  EXPECT_THAT(boost::num_vertices(call_graph.GetGraph()), Eq(2));
  EXPECT_THAT(boost::num_edges(call_graph.GetGraph()), Eq(1));

  const auto func_a = call_graph.GetVertex(0x1000);
  ASSERT_THAT(func_a, Ne(CallGraph::kInvalidVertex));
  const auto func_b = call_graph.GetVertex(0x2000);
  ASSERT_THAT(func_b, Ne(CallGraph::kInvalidVertex));
  EXPECT_THAT(call_graph.FindEdge(func_b, func_a).second, IsTrue());
}

TEST(CallGraphReadTest, SourceVertexIndexOutOfRange) {
  for (const int32_t bad_index : {-1, 2, std::numeric_limits<int32_t>::min(),
                                  std::numeric_limits<int32_t>::max()}) {
    BinExport2 proto = MakeValidCallGraphProto();
    proto.mutable_call_graph()->mutable_edge(0)->set_source_vertex_index(
        bad_index);

    CallGraph call_graph;
    EXPECT_THAT(call_graph.Read(proto, "test.BinExport"),
                StatusIs(absl::StatusCode::kFailedPrecondition,
                         HasSubstr("source_vertex_index")));
    EXPECT_THAT(boost::num_vertices(call_graph.GetGraph()), Eq(0));
  }
}

TEST(CallGraphReadTest, TargetVertexIndexOutOfRange) {
  for (const int32_t bad_index : {-1, 2, std::numeric_limits<int32_t>::min(),
                                  std::numeric_limits<int32_t>::max()}) {
    BinExport2 proto = MakeValidCallGraphProto();
    proto.mutable_call_graph()->mutable_edge(0)->set_target_vertex_index(
        bad_index);

    CallGraph call_graph;
    EXPECT_THAT(call_graph.Read(proto, "test.BinExport"),
                StatusIs(absl::StatusCode::kFailedPrecondition,
                         HasSubstr("target_vertex_index")));
    EXPECT_THAT(boost::num_vertices(call_graph.GetGraph()), Eq(0));
  }
}

TEST(CallGraphReadTest, EdgeWithNoVertices) {
  BinExport2 proto;
  proto.mutable_call_graph()->add_edge();

  CallGraph call_graph;
  EXPECT_THAT(call_graph.Read(proto, "test.BinExport"),
              StatusIs(absl::StatusCode::kFailedPrecondition,
                       HasSubstr("source_vertex_index")));
  EXPECT_THAT(boost::num_vertices(call_graph.GetGraph()), Eq(0));
}

}  // namespace
}  // namespace security::bindiff
